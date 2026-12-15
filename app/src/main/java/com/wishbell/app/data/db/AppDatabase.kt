package com.wishbell.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [EventEntity::class, CategoryEntity::class],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun eventDao(): EventDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        private const val DB_NAME = "wishbell.db"

        @Volatile
        private var instance: AppDatabase? = null

        /**
         * v1 -> v2: fixes categories appearing multiple times ("Family",
         * "Others", etc). Root cause: two independent default-category
         * seeding paths (this class's onCreate callback, and
         * WishBellApp.onCreate's defensive re-seed) both guarded only by a
         * non-atomic "is the table empty?" check, with no uniqueness
         * constraint on the category name — so on first launch both could
         * observe an empty table before either had committed its insert,
         * each inserting a full "Family/Friends/Work/Other" set.
         *
         * This migration repairs any install that already hit that bug
         * (keeping the lowest-id row per duplicated name and repointing any
         * event that referenced a since-removed duplicate onto the kept
         * row, so no event silently loses its category), then adds the
         * unique index that makes the bug impossible going forward.
         */
        // internal (not private): CategoryMigrationTest exercises this
        // directly against a minimal raw schema so the dedup logic itself
        // is verified without needing to hand-reconstruct Room's full v1
        // entity schema (column types/FKs/other indices) in a test, which
        // would risk false failures unrelated to the migration's own logic.
        internal val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TEMP TABLE _category_keep AS SELECT MIN(id) AS keep_id, name FROM categories GROUP BY name"
                )
                db.execSQL(
                    """
                    UPDATE events SET categoryId = (
                        SELECT k.keep_id FROM _category_keep k
                        JOIN categories c ON c.name = k.name
                        WHERE c.id = events.categoryId
                    )
                    WHERE categoryId IN (
                        SELECT c.id FROM categories c
                        JOIN _category_keep k ON k.name = c.name
                        WHERE c.id != k.keep_id
                    )
                    """.trimIndent()
                )
                db.execSQL("DELETE FROM categories WHERE id NOT IN (SELECT keep_id FROM _category_keep)")
                db.execSQL("DROP TABLE _category_keep")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name ON categories(name)")
            }
        }

        /** Migrations are declared up front so schema changes never force a
         * destructive fallback and wipe a user's saved events. */
        private val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        fun get(context: Context, seedScope: CoroutineScope = CoroutineScope(Dispatchers.IO)): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DB_NAME)
                    .addMigrations(*MIGRATIONS)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            seedScope.launch {
                                instance?.categoryDao()?.insertAll(DefaultCategories.seed(context.applicationContext))
                            }
                        }
                    })
                    .build()
                    .also { instance = it }
            }
        }

        /** Closes the current singleton and clears it so the next [get] call
         * opens a brand new connection against whatever is now on disk.
         * Used by restore-from-backup, which overwrites the db file out
         * from under any open connection. */
        fun closeAndClearInstance() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }

        fun dbFileName(): String = DB_NAME
    }
}
