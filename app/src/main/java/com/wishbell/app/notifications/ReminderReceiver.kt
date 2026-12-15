package com.wishbell.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wishbell.app.R
import com.wishbell.app.WishBellApp
import com.wishbell.app.data.model.EventType
import com.wishbell.app.domain.DateCalculations
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Fires when an alarm scheduled by [NotificationScheduler] goes off. Looks
 * the event up fresh from the database (never trusts stale data baked into
 * the alarm itself), posts the notification, records dedupe state, and
 * re-arms the next occurrence for this same (event, offset) pair.
 */
class ReminderReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_FIRE = "com.wishbell.app.action.FIRE_REMINDER"
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_OFFSET_DAYS = "extra_offset_days"
        const val EXTRA_OFFSET_INDEX = "extra_offset_index"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        val offsetDays = intent.getIntExtra(EXTRA_OFFSET_DAYS, 0)
        if (eventId < 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(context, eventId, offsetDays)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handle(context: Context, eventId: Long, offsetDays: Int) {
        val app = WishBellApp.from(context)
        val repo = app.container.eventRepository
        val prefs = app.container.userPreferences
        val scheduler = app.container.notificationScheduler

        val event = repo.getEvent(eventId) ?: return

        val today = LocalDate.now()
        val occurrence = DateCalculations.nextOccurrence(event, today.minusDays(offsetDays.toLong().coerceAtLeast(0)))
            ?: DateCalculations.nextOccurrence(event, today)
            ?: return
        val occurrenceKey = DateCalculations.occurrenceKey(occurrence) + "|" + offsetDays

        if (repo.wasNotified(eventId, occurrenceKey)) {
            // Already handled (e.g. both the exact alarm and a safety-net
            // pass tried to fire this same reminder). Still make sure the
            // next occurrence is armed before bailing out.
            scheduler.reschedule(event)
            return
        }

        val daysLeft = DateCalculations.daysUntil(event, today) ?: 0
        val occasionWord = when (event.type) {
            EventType.BIRTHDAY -> context.getString(R.string.occasion_birthday)
            EventType.ANNIVERSARY -> context.getString(R.string.occasion_anniversary)
            EventType.CUSTOM -> context.getString(R.string.occasion_custom)
        }

        val title: String
        val body: String
        if (daysLeft <= 0) {
            title = context.getString(R.string.notification_today_title, event.name, occasionWord)
            body = context.getString(R.string.notification_today_body, event.name)
        } else {
            title = context.getString(R.string.notification_upcoming_title, event.name, occasionWord)
            body = context.getString(R.string.notification_upcoming_body, daysLeft, event.name)
        }

        val showPhotos = prefs.showPhotosInNotifications.first()
        val showOnLockScreen = prefs.showPhotosOnLockScreen.first()

        NotificationHelper.showReminder(
            context = context,
            event = event,
            occurrenceKey = occurrenceKey,
            titleText = title,
            bodyText = body,
            showPhoto = showPhotos,
            showOnLockScreen = showOnLockScreen,
            fallbackIconRes = NotificationHelper.fallbackIconFor(event.type)
        )

        repo.markNotified(eventId, occurrenceKey)

        // Re-arm the next future occurrence for every offset on this event.
        scheduler.reschedule(event)
    }
}
