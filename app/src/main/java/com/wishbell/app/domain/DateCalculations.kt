package com.wishbell.app.domain

import com.wishbell.app.data.db.EventEntity
import com.wishbell.app.data.model.Recurrence
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * All calendar math for events lives here, in one place, so every screen
 * (home countdown, calendar grid, notification scheduler, widget) agrees on
 * what "next occurrence" means — including the two cases that are easy to
 * get wrong:
 *
 *  - A Feb 29 birthday in a non-leap year is celebrated on Feb 28. This is
 *    the most common real-world convention and, crucially, is *consistent*
 *    from one non-leap year to the next (it never silently jumps to Mar 1
 *    one year and Feb 28 the next).
 *  - A day-31 monthly recurrence in a 30-day (or 28/29-day) month clamps to
 *    that month's last real day, rather than overflowing into the next
 *    month.
 */
object DateCalculations {

    /** Clamp [day] into a valid day-of-month for [month] in [year]. */
    fun clampDay(year: Int, month: Int, day: Int): Int {
        val lastDay = YearMonth.of(year, month).lengthOfMonth()
        return day.coerceIn(1, lastDay)
    }

    /**
     * The next time this event occurs on or after [today]. Returns null only
     * for a ONCE event whose single occurrence has already passed.
     */
    fun nextOccurrence(event: EventEntity, today: LocalDate = LocalDate.now()): LocalDate? {
        return when (event.recurrence) {
            Recurrence.ONCE -> {
                val year = event.eventYear ?: today.year
                val day = clampDay(year, event.eventMonth, event.eventDay)
                val date = LocalDate.of(year, event.eventMonth, day)
                if (date.isBefore(today)) null else date
            }
            Recurrence.YEARLY -> {
                var year = today.year
                var candidate = LocalDate.of(year, event.eventMonth, clampDay(year, event.eventMonth, event.eventDay))
                if (candidate.isBefore(today)) {
                    year += 1
                    candidate = LocalDate.of(year, event.eventMonth, clampDay(year, event.eventMonth, event.eventDay))
                }
                candidate
            }
            Recurrence.MONTHLY -> {
                var candidate = LocalDate.of(today.year, today.month, clampDay(today.year, today.monthValue, event.eventDay))
                if (candidate.isBefore(today)) {
                    val next = candidate.plusMonths(1)
                    candidate = LocalDate.of(next.year, next.month, clampDay(next.year, next.monthValue, event.eventDay))
                }
                candidate
            }
        }
    }

    /** Whole days from [today] until the next occurrence; 0 means "today". */
    fun daysUntil(event: EventEntity, today: LocalDate = LocalDate.now()): Int? {
        val next = nextOccurrence(event, today) ?: return null
        return ChronoUnit.DAYS.between(today, next).toInt()
    }

    fun isToday(event: EventEntity, today: LocalDate = LocalDate.now()): Boolean = daysUntil(event, today) == 0

    /** The age/anniversary number this occurrence marks, if a birth/start
     * year was recorded. Null if the user chose not to record a year. */
    fun upcomingAgeOrYearNumber(event: EventEntity, today: LocalDate = LocalDate.now()): Int? {
        val startYear = event.eventYear ?: return null
        val next = nextOccurrence(event, today) ?: return null
        return next.year - startYear
    }

    /**
     * Stable identifier for "this specific occurrence" (e.g. "2027-03-02"),
     * used to remember which occurrence a reminder has already fired for so
     * the same birthday never double-notifies if the alarm fires twice
     * (e.g. once from an exact alarm and once from a WorkManager safety-net
     * pass after a reboot).
     */
    fun occurrenceKey(date: LocalDate): String = date.toString()

    /** All occurrences of [event] that fall within [start]..[end] inclusive,
     * used to populate the calendar screen. Bounded to avoid runaway loops
     * for ONCE events whose single date is outside the range. */
    fun occurrencesInRange(event: EventEntity, start: LocalDate, end: LocalDate): List<LocalDate> {
        if (end.isBefore(start)) return emptyList()
        val results = mutableListOf<LocalDate>()
        when (event.recurrence) {
            Recurrence.ONCE -> {
                val year = event.eventYear ?: start.year
                val day = clampDay(year, event.eventMonth, event.eventDay)
                val date = LocalDate.of(year, event.eventMonth, day)
                if (!date.isBefore(start) && !date.isAfter(end)) results += date
            }
            Recurrence.YEARLY -> {
                for (year in start.year..end.year) {
                    val day = clampDay(year, event.eventMonth, event.eventDay)
                    val date = LocalDate.of(year, event.eventMonth, day)
                    if (!date.isBefore(start) && !date.isAfter(end)) results += date
                }
            }
            Recurrence.MONTHLY -> {
                var cursor = YearMonth.from(start)
                val endMonth = YearMonth.from(end)
                while (!cursor.isAfter(endMonth)) {
                    val day = clampDay(cursor.year, cursor.monthValue, event.eventDay)
                    val date = LocalDate.of(cursor.year, cursor.monthValue, day)
                    if (!date.isBefore(start) && !date.isAfter(end)) results += date
                    cursor = cursor.plusMonths(1)
                }
            }
        }
        return results
    }
}
