package com.wishbell.app.data.db

import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

// A throwaway schema containing only the columns AppDatabase.MIGRATION_1_2's
// SQL actually touches (categories.id/name, events.id/categoryId). Using
// Room's own builder to create it (rather than hand-rolling a
// SupportSQLiteOpenHelper) gets us a real, correctly-wired
// SupportSQLiteDatabase without needing to reconstruct every column/type/FK
// of the real app's v1 schema - which would risk a false test failure from
// an unrelated schema mismatch rather than from the dedup logic itself.
@Entity(tableName = "categories")
internal data class MinimalCategoryRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String)

@Entity(tableName = "events")
internal data class MinimalEventRow(@PrimaryKey(autoGenerate = true) val id: Long = 0, val categoryId: Long?)

@Database(entities = [MinimalCategoryRow::class, MinimalEventRow::class], version = 1, exportSchema = false)
internal abstract class MinimalSchemaDb : RoomDatabase()

/**
 * Verifies the actual SQL inside AppDatabase.MIGRATION_1_2 - the repair for
 * an install that already hit the category-duplication bug before this fix
 * - by running it directly (via its real `internal` migrate() function, not
 * a copy) against hand-seeded duplicate data.
 */
@RunWith(AndroidJUnit4::class)
class CategoryMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val dbName = "migration-test-${UUID.randomUUID()}.db"
    private lateinit var minimalDb: MinimalSchemaDb

    @After
    fun tearDown() {
        minimalDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration_dedupesDuplicateCategoriesAndRepointsEvents() {
        minimalDb = Room.databaseBuilder(context, MinimalSchemaDb::class.java, dbName).build()
        val db = minimalDb.openHelper.writableDatabase

        // Simulate the exact data the startup race used to produce: two
        // full duplicate sets of category names, with some events already
        // pointing at the *second* (higher-id) copy of a name.
        db.execSQL("INSERT INTO categories (id, name) VALUES (1, 'Family')")
        db.execSQL("INSERT INTO categories (id, name) VALUES (2, 'Friends')")
        db.execSQL("INSERT INTO categories (id, name) VALUES (3, 'Work')")
        db.execSQL("INSERT INTO categories (id, name) VALUES (4, 'Other')")
        db.execSQL("INSERT INTO categories (id, name) VALUES (5, 'Family')")
        db.execSQL("INSERT INTO categories (id, name) VALUES (6, 'Friends')")
        db.execSQL("INSERT INTO categories (id, name) VALUES (7, 'Work')")
        db.execSQL("INSERT INTO categories (id, name) VALUES (8, 'Other')")
        // One user-created custom category with a unique name - must be untouched.
        db.execSQL("INSERT INTO categories (id, name) VALUES (9, 'Book Club')")

        db.execSQL("INSERT INTO events (id, categoryId) VALUES (100, 5)")  // references a duplicate "Family" row
        db.execSQL("INSERT INTO events (id, categoryId) VALUES (101, 1)")  // already references the row that will be kept
        db.execSQL("INSERT INTO events (id, categoryId) VALUES (102, 9)")  // references the untouched custom category
        db.execSQL("INSERT INTO events (id, categoryId) VALUES (103, NULL)") // must not crash the migration

        AppDatabase.MIGRATION_1_2.migrate(db)

        val remainingNames = mutableListOf<String>()
        db.query("SELECT id, name FROM categories ORDER BY id").use { cursor ->
            while (cursor.moveToNext()) {
                remainingNames.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
            }
        }
        assertEquals(
            "exactly one row per distinct name must remain, lowest id kept",
            listOf("Family", "Friends", "Work", "Other", "Book Club"),
            remainingNames
        )

        fun categoryIdFor(eventId: Int): Long {
            db.query("SELECT categoryId FROM events WHERE id = $eventId").use { cursor ->
                cursor.moveToFirst()
                return cursor.getLong(0)
            }
        }
        assertEquals("event pointing at a removed duplicate must be repointed to the kept row", 1L, categoryIdFor(100))
        assertEquals("event already pointing at the kept row must be untouched", 1L, categoryIdFor(101))
        assertEquals("event referencing an unrelated category must be untouched", 9L, categoryIdFor(102))

        var rejectedDuplicateInsert = false
        try {
            db.execSQL("INSERT INTO categories (name) VALUES ('Family')")
        } catch (e: Exception) {
            rejectedDuplicateInsert = true
        }
        assertTrue("unique index on name must reject a new duplicate after migration", rejectedDuplicateInsert)
    }
}
