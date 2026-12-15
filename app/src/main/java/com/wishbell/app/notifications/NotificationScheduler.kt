package com.wishbell.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.wishbell.app.data.db.EventEntity
import com.wishbell.app.data.model.Recurrence
import com.wishbell.app.domain.DateCalculations
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Schedules and cancels the OS alarms backing each event's reminders.
 *
 * One (event, reminder-offset) pair = one alarm. Alarms are one-shot: each
 * time [ReminderReceiver] fires it re-arms the *next* future occurrence for
 * that same (event, offset) pair, so a YEARLY birthday keeps reminding every
 * year without ever needing more than one alarm scheduled at a time per
 * offset.
 *
 * Request codes are derived deterministically from (eventId, offsetIndex) so
 * rescheduling the same pair always replaces the previous alarm instead of
 * stacking duplicates, and canceling is possible without first reading back
 * what was scheduled.
 */
class NotificationScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    companion object {
        private const val MAX_OFFSETS_PER_EVENT = 10
        private const val REQUEST_CODE_MULTIPLIER = 10
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() == true
        } else true
    }

    /** Cancels any previously scheduled alarms for [event] and schedules
     * fresh ones from its current configuration. Call this after every
     * create/edit/delete and from the boot / timezone-change safety net. */
    fun reschedule(event: EventEntity, now: LocalDateTime = LocalDateTime.now()) {
        cancelAll(event.id)
        if (!event.remindersEnabled) return

        event.reminderDaysBefore.distinct().take(MAX_OFFSETS_PER_EVENT).forEachIndexed { index, offsetDays ->
            scheduleOffset(event, offsetDays, index, now)
        }
    }

    fun cancelAll(eventId: Long) {
        for (index in 0 until MAX_OFFSETS_PER_EVENT) {
            val pi = pendingIntentFor(eventId, index, create = false) ?: continue
            alarmManager?.cancel(pi)
            pi.cancel()
        }
    }

    private fun scheduleOffset(event: EventEntity, offsetDays: Int, offsetIndex: Int, now: LocalDateTime) {
        val fireAt = nextFireTime(event, offsetDays, now) ?: return
        val pendingIntent = pendingIntentFor(event.id, offsetIndex, create = true, offsetDays = offsetDays) ?: return
        val triggerAtMillis = fireAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val manager = alarmManager ?: return
        try {
            if (canScheduleExactAlarms()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                // Exact-alarm permission not granted: still remind the user,
                // just without the exactness guarantee. Never silently drop
                // the reminder.
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    /** Computes the next date/time at which the [offsetDays]-before reminder
     * for [event] should fire, skipping any occurrence whose reminder
     * moment has already passed (e.g. the app was just installed three days
     * before a birthday with a 7-day-before reminder — that offset simply
     * waits for next year rather than firing immediately in the past). */
    private fun nextFireTime(event: EventEntity, offsetDays: Int, now: LocalDateTime): LocalDateTime? {
        var searchFrom: LocalDate = now.toLocalDate()
        repeat(6) { // enough iterations to skip past several ONCE/MONTHLY cycles if needed
            val occurrence = DateCalculations.nextOccurrence(event, searchFrom) ?: return null
            val fireDate = occurrence.minusDays(offsetDays.toLong())
            val fireDateTime = fireDate.atTime(event.reminderHour, event.reminderMinute)
            if (fireDateTime.isAfter(now)) return fireDateTime
            if (event.recurrence == Recurrence.ONCE) return null
            // This occurrence's reminder moment already passed — advance the
            // search past this occurrence and try the next one.
            searchFrom = occurrence.plusDays(1)
        }
        return null
    }

    private fun pendingIntentFor(eventId: Long, offsetIndex: Int, create: Boolean, offsetDays: Int = 0): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_FIRE
            putExtra(ReminderReceiver.EXTRA_EVENT_ID, eventId)
            putExtra(ReminderReceiver.EXTRA_OFFSET_DAYS, offsetDays)
            putExtra(ReminderReceiver.EXTRA_OFFSET_INDEX, offsetIndex)
        }
        val flags = (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE) or
            PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode(eventId, offsetIndex), intent, flags)
    }

    private fun requestCode(eventId: Long, offsetIndex: Int): Int {
        // Stable, collision-free for realistic event counts: (id mod 2^20) * 10 + offsetIndex.
        val safeId = (eventId % 1_000_000L).toInt()
        return safeId * REQUEST_CODE_MULTIPLIER + offsetIndex
    }
}
