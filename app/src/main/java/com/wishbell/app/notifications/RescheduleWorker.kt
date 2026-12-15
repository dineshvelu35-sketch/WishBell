package com.wishbell.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.wishbell.app.WishBellApp

/**
 * Re-arms every reminder alarm from what's currently in the database.
 * Runs after boot, a package update, or a system time/timezone change —
 * all situations where AlarmManager has either forgotten every alarm
 * (reboot) or where previously-computed trigger times may now be wrong
 * (timezone/time changes). Using WorkManager rather than doing this work
 * directly in the BroadcastReceiver means it reliably survives even if the
 * receiver's process is killed mid-work.
 */
class RescheduleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val app = WishBellApp.from(applicationContext)
            val scheduler = app.container.notificationScheduler
            val events = app.container.eventRepository.getRemindableEvents()
            events.forEach { scheduler.reschedule(it) }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "wishbell_reschedule_all"
    }
}
