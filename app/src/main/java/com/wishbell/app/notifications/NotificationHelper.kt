package com.wishbell.app.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import com.wishbell.app.MainActivity
import com.wishbell.app.R
import com.wishbell.app.data.db.EventEntity
import com.wishbell.app.data.model.EventType
import java.io.File

object NotificationHelper {

    const val CHANNEL_REMINDERS = "wishbell_reminders"
    private const val REQUEST_CODE_BASE_CONTENT = 500_000
    private const val REQUEST_CODE_BASE_WISH = 600_000

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_REMINDERS) != null) return
        val channel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notification_channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_reminders_desc)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Builds and posts the reminder notification for [event]. Deliberately
     * never calls setFullScreenIntent — a birthday reminder must never hijack
     * the lock screen the way an alarm clock does.
     */
    fun showReminder(
        context: Context,
        event: EventEntity,
        occurrenceKey: String,
        titleText: String,
        bodyText: String,
        showPhoto: Boolean,
        showOnLockScreen: Boolean,
        fallbackIconRes: Int
    ) {
        ensureChannels(context)

        val contentPendingIntent = navigatePendingIntent(
            context, event.id, REQUEST_CODE_BASE_CONTENT + event.id.toInt(), focusWish = false
        )
        val wishPendingIntent = navigatePendingIntent(
            context, event.id, REQUEST_CODE_BASE_WISH + event.id.toInt(), focusWish = true
        )

        val photoBitmap: Bitmap? = if (showPhoto && event.photoPath != null) {
            decodeBitmapSafely(event.photoPath)
        } else null

        val builder = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setContentTitle(titleText)
            .setContentText(bodyText)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .addAction(0, context.getString(R.string.action_view_birthday), contentPendingIntent)
            .addAction(0, context.getString(R.string.action_send_wish), wishPendingIntent)

        if (!showOnLockScreen) {
            // Still show the notification, just redact the sensitive bits
            // (name + photo) from the lock screen.
            val publicVersion = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_notification_bell)
                .setContentTitle(context.getString(R.string.notification_title_generic))
                .setAutoCancel(true)
                .build()
            builder.setPublicVersion(publicVersion)
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }

        if (photoBitmap != null) {
            builder
                .setLargeIcon(photoBitmap)
                .setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(photoBitmap)
                        .bigLargeIcon(null as Bitmap?)
                        .setBigContentTitle(titleText)
                        .setSummaryText(bodyText)
                )
        } else {
            builder
                .setLargeIcon(BitmapFactory.decodeResource(context.resources, fallbackIconRes))
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.notify(notificationIdFor(event.id, occurrenceKey), builder.build())
    }

    fun showTestNotification(context: Context) {
        ensureChannels(context)
        val pendingIntent = PendingIntent.getActivity(
            context, 999_999,
            Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification: Notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setContentTitle(context.getString(R.string.test_notification_title))
            .setContentText(context.getString(R.string.test_notification_body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        context.getSystemService(NotificationManager::class.java)?.notify(999_999, notification)
    }

    private fun navigatePendingIntent(context: Context, eventId: Long, requestCode: Int, focusWish: Boolean): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_NAVIGATE_EVENT_ID, eventId)
            putExtra(MainActivity.EXTRA_NAVIGATE_FOCUS_WISH, focusWish)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun decodeBitmapSafely(path: String): Bitmap? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    /** Stable per-occurrence notification id so re-posting the same
     * occurrence updates/replaces rather than stacking duplicates, while a
     * different occurrence (next year) gets its own slot. */
    private fun notificationIdFor(eventId: Long, occurrenceKey: String): Int =
        (eventId.toString() + occurrenceKey).hashCode()

    fun fallbackIconFor(type: EventType): Int = when (type) {
        EventType.BIRTHDAY -> R.drawable.ic_category_birthday
        EventType.ANNIVERSARY -> R.drawable.ic_category_anniversary
        EventType.CUSTOM -> R.drawable.ic_category_custom
    }
}
