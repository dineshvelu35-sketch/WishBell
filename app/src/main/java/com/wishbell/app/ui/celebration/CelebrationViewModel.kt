package com.wishbell.app.ui.celebration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wishbell.app.data.model.AppLanguage
import com.wishbell.app.data.prefs.UserPreferences
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.domain.DateCalculations
import com.wishbell.app.domain.WishGenerator
import com.wishbell.app.photo.PhotoManager
import com.wishbell.app.ui.common.EventUi
import com.wishbell.app.ui.common.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class CelebrationUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val event: EventUi? = null,
    val wishes: List<String> = emptyList()
)

class CelebrationViewModel(
    private val repository: EventRepository,
    private val photoManager: PhotoManager,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private var loadedId: Long = -1

    private val _state = MutableStateFlow(CelebrationUiState())
    val state: StateFlow<CelebrationUiState> = _state

    fun load(eventId: Long) {
        if (loadedId == eventId) return
        loadedId = eventId
        viewModelScope.launch {
            combine(
                repository.observeEvent(eventId),
                repository.observeCategories(),
                userPreferences.language
            ) { event, categories, language -> Triple(event, categories, language) }
                .collect { (event, categories, language) ->
                    if (event == null) {
                        _state.value = CelebrationUiState(isLoading = false, notFound = true)
                        return@collect
                    }
                    val category = categories.find { it.id == event.categoryId }
                    val ui = event.toUi(category, LocalDate.now())
                    val wishes = WishGenerator.wishesFor(event.name, event.type, language, ui.ageOrYearNumber)
                    _state.value = CelebrationUiState(isLoading = false, notFound = false, event = ui, wishes = wishes)
                }
        }
    }
}
