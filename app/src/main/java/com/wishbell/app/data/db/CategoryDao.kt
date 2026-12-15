package com.wishbell.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    suspend fun getAllOnce(): List<CategoryEntity>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    // IGNORE (not REPLACE): this is only ever called to seed default
    // categories. REPLACE only de-duplicates on the primary key, which is
    // autoGenerate, so two concurrent seed attempts would each insert a full
    // set of distinct rows with the same (now uniquely-indexed) name; IGNORE
    // relies on the unique index on `name` to silently skip a name that's
    // already present, making seeding safe to call more than once or from
    // more than one place at app startup.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity): Long

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    // A plain UPDATE, deliberately not upsert()/REPLACE: events.categoryId
    // has an ON DELETE SET NULL foreign key against categories.id, and
    // INSERT OR REPLACE performs a delete-then-insert of the conflicting
    // row, which would fire that action and null out every event's
    // category before the "replacement" row with the same id lands back in.
    // UPDATE never deletes the row, so no such cascade can fire.
    @Query("UPDATE categories SET name = :name WHERE id = :id")
    suspend fun renameCategory(id: Long, name: String)
}
