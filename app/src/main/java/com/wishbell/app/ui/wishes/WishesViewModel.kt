package com.wishbell.app.ui.wishes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wishbell.app.data.prefs.UserPreferences
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.ui.common.EventUi
import com.wishbell.app.ui.common.toUi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class WishesUiState(
    val isLoading: Boolean = true,
    val events: List<EventUi> = emptyList()
)

/** Lets the user jump straight to "send a wish" for any event, sorted so
 * favourites and the soonest occasions surface first. */
class WishesViewModel(
    repository: EventRepository,
    userPreferences: UserPreferences
) : ViewModel() {

    val uiState: StateFlow<WishesUiState> = combine(
        repository.observeEvents(),
        repository.observeCategories()
    ) { events, categories ->
        val categoryMap = categories.associateBy { it.id }
        val uiEvents = events
            .map { it.toUi(categoryMap[it.categoryId]) }
            .sortedWith(compareByDescending<EventUi> { it.isFavourite }.thenBy { it.daysLeft })
        WishesUiState(isLoading = false, events = uiEvents)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WishesUiState())
}
