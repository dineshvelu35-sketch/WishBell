package com.wishbell.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.wishbell.app.data.model.AppLanguage
import com.wishbell.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wishbell_prefs")

/**
 * All user-configurable settings, backed by DataStore so changes survive
 * process death and apply instantly without a restart.
 */
class UserPreferences(private val context: Context) {

    /** Read-only escape hatch for callers that need an application Context
     * and don't otherwise hold one (mirrors [com.wishbell.app.photo.PhotoManager.appContext]). */
    val appContext: Context get() = context.applicationContext

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val DEFAULT_REMINDER_HOUR = intPreferencesKey("default_reminder_hour")
        val DEFAULT_REMINDER_MINUTE = intPreferencesKey("default_reminder_minute")
        val SHOW_PHOTOS_IN_NOTIFICATIONS = booleanPreferencesKey("show_photos_in_notifications")
        val SHOW_PHOTOS_ON_LOCK_SCREEN = booleanPreferencesKey("show_photos_on_lock_screen")
        val WIDGET_SHOW_PHOTO = booleanPreferencesKey("widget_show_photo")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LAST_BACKUP_TIMESTAMP = stringPreferencesKey("last_backup_timestamp")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    val language: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE]?.let { tag -> AppLanguage.entries.find { it.tag == tag } } ?: AppLanguage.ENGLISH
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.tag }
    }

    val defaultReminderTime: Flow<Pair<Int, Int>> = context.dataStore.data.map { prefs ->
        (prefs[Keys.DEFAULT_REMINDER_HOUR] ?: 9) to (prefs[Keys.DEFAULT_REMINDER_MINUTE] ?: 0)
    }

    suspend fun setDefaultReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.DEFAULT_REMINDER_HOUR] = hour
            it[Keys.DEFAULT_REMINDER_MINUTE] = minute
        }
    }

    val showPhotosInNotifications: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.SHOW_PHOTOS_IN_NOTIFICATIONS] ?: true
    }

    suspend fun setShowPhotosInNotifications(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PHOTOS_IN_NOTIFICATIONS] = enabled }
    }

    /** Separate, stricter toggle: photos can be hidden specifically from the
     * lock screen (notification still appears, just without the image) even
     * if in-notification photos are otherwise enabled. */
    val showPhotosOnLockScreen: Flow<Boolean> = context.dataStore.data.map {
        it[Keys.SHOW_PHOTOS_ON_LOCK_SCREEN] ?: true
    }

    suspend fun setShowPhotosOnLockScreen(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_PHOTOS_ON_LOCK_SCREEN] = enabled }
    }

    val widgetShowPhoto: Flow<Boolean> = context.dataStore.data.map { it[Keys.WIDGET_SHOW_PHOTO] ?: true }

    suspend fun setWidgetShowPhoto(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WIDGET_SHOW_PHOTO] = enabled }
    }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    val lastBackupTimestamp: Flow<String?> = context.dataStore.data.map { it[Keys.LAST_BACKUP_TIMESTAMP] }

    suspend fun setLastBackupTimestamp(iso: String) {
        context.dataStore.edit { it[Keys.LAST_BACKUP_TIMESTAMP] = iso }
    }
}
