package com.wishbell.app

import android.content.Context
import com.wishbell.app.backup.BackupManager
import com.wishbell.app.data.db.AppDatabase
import com.wishbell.app.data.prefs.UserPreferences
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.notifications.NotificationScheduler
import com.wishbell.app.photo.PhotoManager

/**
 * Hand-rolled dependency container. The app is small and offline-only, so a
 * full DI framework (Hilt/Koin) would add build complexity (extra KSP/KAPT
 * passes, more moving parts to go wrong offline) without real benefit here.
 * Every dependency is a plain, cheaply-constructed singleton.
 */
class AppContainer(private val appContext: Context) {

    val database: AppDatabase by lazy { AppDatabase.get(appContext) }

    val userPreferences: UserPreferences by lazy { UserPreferences(appContext) }

    val eventRepository: EventRepository by lazy {
        EventRepository(database.eventDao(), database.categoryDao())
    }

    val photoManager: PhotoManager by lazy { PhotoManager(appContext) }

    val notificationScheduler: NotificationScheduler by lazy {
        NotificationScheduler(appContext)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(appContext, database, userPreferences, photoManager)
    }
}
