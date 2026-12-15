package com.wishbell.app.ui.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.notifications.NotificationScheduler
import com.wishbell.app.photo.PhotoManager
import com.wishbell.app.ui.common.EventUi
import com.wishbell.app.ui.common.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EventsUiState(
    val isLoading: Boolean = true,
    val query: String = "",
    val selectedCategoryId: Long? = null,
    val categories: List<CategoryOption> = emptyList(),
    val events: List<EventUi> = emptyList()
)

data class CategoryOption(val id: Long, val name: String, val colorHex: String)

class EventsViewModel(
    private val repository: EventRepository,
    private val photoManager: PhotoManager,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val selectedCategoryId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<EventsUiState> = combine(
        repository.observeEvents(),
        repository.observeCategories(),
        query,
        selectedCategoryId
    ) { events, categories, q, categoryFilter ->
        val categoryMap = categories.associateBy { it.id }
        val filtered = events
            .filter { categoryFilter == null || it.categoryId == categoryFilter }
            .filter { q.isBlank() || it.name.contains(q, ignoreCase = true) }
            .map { it.toUi(categoryMap[it.categoryId]) }
            .sortedBy { it.name.lowercase() }

        EventsUiState(
            isLoading = false,
            query = q,
            selectedCategoryId = categoryFilter,
            categories = categories.map { CategoryOption(it.id, it.name, it.colorHex) },
            events = filtered
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EventsUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onCategorySelected(id: Long?) {
        selectedCategoryId.value = id
    }

    fun deleteEvent(eventId: Long) {
        viewModelScope.launch {
            val event = repository.getEvent(eventId) ?: return@launch
            notificationScheduler.cancelAll(eventId)
            photoManager.deletePhoto(event.photoPath)
            repository.deleteEventById(eventId)
        }
    }
}
