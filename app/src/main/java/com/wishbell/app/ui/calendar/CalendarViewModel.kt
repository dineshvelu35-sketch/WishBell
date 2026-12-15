package com.wishbell.app.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.domain.DateCalculations
import com.wishbell.app.ui.common.EventUi
import com.wishbell.app.ui.common.toUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

data class CalendarDay(
    val date: LocalDate,
    val inCurrentMonth: Boolean,
    val hasEvents: Boolean
)

data class CalendarUiState(
    val month: YearMonth = YearMonth.now(),
    val days: List<CalendarDay> = emptyList(),
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedDayEvents: List<EventUi> = emptyList()
)

class CalendarViewModel(private val repository: EventRepository) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<CalendarUiState> = combine(
        repository.observeEvents(),
        repository.observeCategories(),
        month,
        selectedDate
    ) { events, categories, currentMonth, selected ->
        val categoryMap = categories.associateBy { it.id }
        val gridStart = currentMonth.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val gridEnd = currentMonth.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))

        val occurrenceDates = events.flatMap { event ->
            DateCalculations.occurrencesInRange(event, gridStart, gridEnd).map { it to event }
        }
        val byDate = occurrenceDates.groupBy({ it.first }, { it.second })

        val days = generateSequence(gridStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(gridEnd) }
            .map { date ->
                CalendarDay(
                    date = date,
                    inCurrentMonth = YearMonth.from(date) == currentMonth,
                    hasEvents = byDate.containsKey(date)
                )
            }
            .toList()

        val selectedEvents = (byDate[selected] ?: emptyList())
            .map { it.toUi(categoryMap[it.categoryId], selected) }
            .sortedBy { it.name.lowercase() }

        CalendarUiState(
            month = currentMonth,
            days = days,
            selectedDate = selected,
            selectedDayEvents = selectedEvents
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CalendarUiState())

    fun goToPreviousMonth() {
        month.value = month.value.minusMonths(1)
    }

    fun goToNextMonth() {
        month.value = month.value.plusMonths(1)
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        if (YearMonth.from(date) != month.value) month.value = YearMonth.from(date)
    }
}
