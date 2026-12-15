package com.wishbell.app.data.repo

import com.wishbell.app.data.db.CategoryDao
import com.wishbell.app.data.db.CategoryEntity
import com.wishbell.app.data.db.EventDao
import com.wishbell.app.data.db.EventEntity
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for events and categories. Screens and view models
 * never touch the DAOs directly, which keeps Room (and any future swap of
 * the storage backend) fully isolated from the UI layer.
 */
class EventRepository(
    private val eventDao: EventDao,
    private val categoryDao: CategoryDao
) {
    fun observeEvents(): Flow<List<EventEntity>> = eventDao.observeAll()

    fun observeEvent(id: Long): Flow<EventEntity?> = eventDao.observeById(id)

    fun search(query: String): Flow<List<EventEntity>> = eventDao.search(query)

    fun observeFavourites(): Flow<List<EventEntity>> = eventDao.observeFavourites()

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    suspend fun getEvent(id: Long): EventEntity? = eventDao.getById(id)

    suspend fun getAllEventsOnce(): List<EventEntity> = eventDao.getAllOnce()

    suspend fun getRemindableEvents(): List<EventEntity> = eventDao.getAllWithRemindersEnabled()

    /** Returns the new row id. */
    suspend fun saveEvent(event: EventEntity): Long {
        val toSave = event.copy(updatedAt = System.currentTimeMillis())
        return eventDao.upsert(toSave)
    }

    suspend fun deleteEvent(event: EventEntity) = eventDao.delete(event)

    suspend fun deleteEventById(id: Long) = eventDao.deleteById(id)

    /** True if [occurrenceKey] (e.g. "2027-03-02|7") has already fired a
     * notification for this event — guards against double notifications
     * from overlapping alarm + WorkManager safety-net paths. */
    suspend fun wasNotified(id: Long, occurrenceKey: String): Boolean {
        val raw = eventDao.getNotifiedKeysRaw(id) ?: return false
        return raw.split(",").map { it.trim() }.contains(occurrenceKey)
    }

    suspend fun markNotified(id: Long, occurrenceKey: String) {
        val raw = eventDao.getNotifiedKeysRaw(id) ?: ""
        val existing = if (raw.isBlank()) emptyList() else raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        // Cap history to the most recent 20 keys; this is only ever used for
        // short-term dedupe, not long-term history.
        val updated = (existing + occurrenceKey).takeLast(20)
        eventDao.setNotifiedKeysRaw(id, updated.joinToString(","))
    }

    suspend fun addCategory(category: CategoryEntity): Long = categoryDao.upsert(category)

    suspend fun deleteCategory(category: CategoryEntity) = categoryDao.delete(category)

    suspend fun getCategory(id: Long?): CategoryEntity? = id?.let { categoryDao.getById(it) }

    suspend fun ensureDefaultCategories(seed: () -> List<CategoryEntity>) {
        if (categoryDao.count() == 0) categoryDao.insertAll(seed())
    }

    /**
     * WishBell previously supported a Tamil in-app language, under which a
     * built-in category's name (plain text in Room, matched by
     * [CategoryEntity.iconKey]) could have been renamed to its Tamil
     * translation. Now that the app is English-only, this restores the
     * four built-in categories to their English names on every app start,
     * so an install that had switched to Tamil before this update doesn't
     * keep showing Tamil category names forever. It is keyed by name so
     * existing events' categoryId foreign keys are untouched, and it is a
     * plain UPDATE (not upsert/REPLACE, which would trigger the categoryId
     * ON DELETE SET NULL foreign key and orphan events - see
     * CategoryDao.renameCategory). Idempotent and safe to call on every
     * launch: a category already named correctly is left untouched, and no
     * new rows are ever inserted, so it can't create a duplicate category.
     * User-created categories are never touched.
     */
    suspend fun resetBuiltInCategoriesToEnglish(englishNameByIconKey: Map<String, String>) {
        categoryDao.getAllOnce()
            .filter { it.isBuiltIn }
            .forEach { category ->
                val newName = englishNameByIconKey[category.iconKey]
                if (newName != null && newName != category.name) {
                    categoryDao.renameCategory(category.id, newName)
                }
            }
    }

    suspend fun clearAllEvents() = eventDao.clearAll()
}
