package com.wishbell.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wishbell.app.data.db.EventEntity
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.ui.common.EventUi
import com.wishbell.app.ui.common.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val isLoading: Boolean = true,
    val todayEvents: List<EventUi> = emptyList(),
    val upcoming: List<EventUi> = emptyList(),
    val totalEventCount: Int = 0
)

class HomeViewModel(private val repository: EventRepository) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeEvents(),
        repository.observeCategories()
    ) { events, categories ->
        val categoryMap = categories.associateBy { it.id }
        val today = LocalDate.now()
        val uiEvents = events
            .map { it.toUi(categoryMap[it.categoryId], today) }
            .sortedBy { it.daysLeft }
        HomeUiState(
            isLoading = false,
            todayEvents = uiEvents.filter { it.isToday },
            upcoming = uiEvents.filterNot { it.isToday }.take(15),
            totalEventCount = events.size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun toggleFavourite(eventId: Long) {
        viewModelScope.launch {
            val event: EventEntity = repository.getEvent(eventId) ?: return@launch
            repository.saveEvent(event.copy(isFavourite = !event.isFavourite))
        }
    }
}
