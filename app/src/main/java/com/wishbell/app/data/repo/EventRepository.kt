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
     * Built-in category names are plain text in Room, resolved once at
     * seed time (see [com.wishbell.app.data.db.DefaultCategories.seed]) so a
     * fresh install shows them in the device's language from the start.
     * That means switching the in-app language afterwards does not, by
     * itself, retranslate rows already written to the database. This
     * renames the built-in categories in place (matched by [CategoryEntity.iconKey],
     * which is stable and never shown in the UI) to the newly selected
     * language, keyed by name so existing events' categoryId foreign keys
     * are untouched. User-created categories are left exactly as typed.
     */
    suspend fun relocalizeBuiltInCategories(localizedNameByIconKey: Map<String, String>) {
        categoryDao.getAllOnce()
            .filter { it.isBuiltIn }
            .forEach { category ->
                val newName = localizedNameByIconKey[category.iconKey]
                // renameCategory (a plain UPDATE) on purpose, not upsert():
                // see the note on CategoryDao.renameCategory.
                if (newName != null && newName != category.name) {
                    categoryDao.renameCategory(category.id, newName)
                }
            }
    }

    suspend fun clearAllEvents() = eventDao.clearAll()
}
