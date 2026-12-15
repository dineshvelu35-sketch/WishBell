package com.wishbell.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/** A manual time change, a timezone change, or (defensively) the daily
 * date-change broadcast all mean previously-computed alarm trigger times
 * could now be wrong, so everything is recomputed from the stored
 * month/day/year + the device's current clock. */
class TimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                val request = OneTimeWorkRequestBuilder<RescheduleWorker>().build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    RescheduleWorker.UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
            }
        }
    }
}
