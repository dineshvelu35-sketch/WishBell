package com.wishbell.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM events ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :id")
    fun observeById(id: Long): Flow<EventEntity?>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Long): EventEntity?

    @Query(
        """
        SELECT * FROM events
        WHERE name LIKE '%' || :query || '%'
           OR notes LIKE '%' || :query || '%'
           OR giftIdeas LIKE '%' || :query || '%'
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun search(query: String): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE categoryId = :categoryId")
    fun observeByCategory(categoryId: Long): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE isFavourite = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeFavourites(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE remindersEnabled = 1")
    suspend fun getAllWithRemindersEnabled(): List<EventEntity>

    @Query("SELECT * FROM events")
    suspend fun getAllOnce(): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Delete
    suspend fun delete(event: EventEntity)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT notifiedOccurrenceKeys FROM events WHERE id = :id")
    suspend fun getNotifiedKeysRaw(id: Long): String?

    @Query("UPDATE events SET notifiedOccurrenceKeys = :keysCsv WHERE id = :id")
    suspend fun setNotifiedKeysRaw(id: Long, keysCsv: String)

    @Query("DELETE FROM events")
    suspend fun clearAll()
}
