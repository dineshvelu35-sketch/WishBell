package com.wishbell.app.ui.settings

import android.content.res.Configuration
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wishbell.app.R
import com.wishbell.app.backup.BackupManager
import com.wishbell.app.data.db.CategoryEntity
import com.wishbell.app.data.model.AppLanguage
import com.wishbell.app.data.model.ThemeMode
import com.wishbell.app.data.prefs.UserPreferences
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.notifications.NotificationScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val showPhotosInNotifications: Boolean = true,
    val showPhotosOnLockScreen: Boolean = true,
    val widgetShowPhoto: Boolean = true,
    val categories: List<CategoryEntity> = emptyList(),
    val lastBackupTimestamp: String? = null,
    val exactAlarmsAllowed: Boolean = true,
    val backupMessage: String? = null
)

class SettingsViewModel(
    private val userPreferences: UserPreferences,
    private val backupManager: BackupManager,
    private val eventRepository: EventRepository,
    private val notificationScheduler: NotificationScheduler
) : ViewModel() {

    private data class PrefsPart(
        val themeMode: ThemeMode,
        val language: AppLanguage,
        val reminderTime: Pair<Int, Int>,
        val showPhotosInNotifications: Boolean,
        val showPhotosOnLockScreen: Boolean
    )

    private val prefsPart: kotlinx.coroutines.flow.Flow<PrefsPart> = combine(
        userPreferences.themeMode,
        userPreferences.language,
        userPreferences.defaultReminderTime,
        userPreferences.showPhotosInNotifications,
        userPreferences.showPhotosOnLockScreen
    ) { themeMode, language, reminderTime, showInNotif, showOnLock ->
        PrefsPart(themeMode, language, reminderTime, showInNotif, showOnLock)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        prefsPart,
        userPreferences.widgetShowPhoto,
        eventRepository.observeCategories(),
        userPreferences.lastBackupTimestamp
    ) { part, widgetShowPhoto, categories, lastBackup ->
        SettingsUiState(
            themeMode = part.themeMode,
            language = part.language,
            defaultReminderHour = part.reminderTime.first,
            defaultReminderMinute = part.reminderTime.second,
            showPhotosInNotifications = part.showPhotosInNotifications,
            showPhotosOnLockScreen = part.showPhotosOnLockScreen,
            widgetShowPhoto = widgetShowPhoto,
            categories = categories,
            lastBackupTimestamp = lastBackup,
            exactAlarmsAllowed = notificationScheduler.canScheduleExactAlarms()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { userPreferences.setThemeMode(mode) }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch {
        userPreferences.setLanguage(language)
        // Applies immediately: AppCompatDelegate updates the app's resource
        // configuration and (on API <33) recreates affected Activities with
        // their saved instance state intact, so this does not reset
        // navigation back to Home the way a raw Activity.recreate() call
        // used to risk.
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))

        // Built-in category names are plain text already written to Room
        // (see EventRepository.relocalizeBuiltInCategories) rather than
        // resolved live, so a language switch wouldn't otherwise retranslate
        // them. Resolve the four names directly against the target locale's
        // own Resources, independent of whatever AppCompatDelegate's own
        // propagation timing is, so this is correct even before any
        // Activity has recreated.
        val locale = java.util.Locale.forLanguageTag(language.tag)
        val targetConfig = Configuration(userPreferences.appContext.resources.configuration).apply { setLocale(locale) }
        val localizedContext = userPreferences.appContext.createConfigurationContext(targetConfig)
        eventRepository.relocalizeBuiltInCategories(
            mapOf(
                "family" to localizedContext.getString(R.string.category_family),
                "friends" to localizedContext.getString(R.string.category_friends),
                "work" to localizedContext.getString(R.string.category_work),
                "other" to localizedContext.getString(R.string.category_other)
            )
        )
    }

    fun setDefaultReminderTime(hour: Int, minute: Int) = viewModelScope.launch {
        userPreferences.setDefaultReminderTime(hour, minute)
    }

    fun setShowPhotosInNotifications(enabled: Boolean) = viewModelScope.launch {
        userPreferences.setShowPhotosInNotifications(enabled)
    }

    fun setShowPhotosOnLockScreen(enabled: Boolean) = viewModelScope.launch {
        userPreferences.setShowPhotosOnLockScreen(enabled)
    }

    fun setWidgetShowPhoto(enabled: Boolean) = viewModelScope.launch {
        userPreferences.setWidgetShowPhoto(enabled)
        com.wishbell.app.widget.WidgetUpdater.refresh(userPreferences.appContext)
    }

    fun deleteCategory(category: CategoryEntity) = viewModelScope.launch {
        eventRepository.deleteCategory(category)
    }

    fun createBackup(destination: Uri, onResult: (Boolean, String?) -> Unit) = viewModelScope.launch {
        val result = backupManager.createBackup(destination)
        onResult(result.isSuccess, result.exceptionOrNull()?.message)
    }

    fun restoreBackup(source: Uri, onResult: (Boolean, String?) -> Unit) = viewModelScope.launch {
        val result = backupManager.restoreBackup(source)
        if (result.isSuccess) {
            // The restored events may have different reminder settings than
            // whatever was previously scheduled; re-arm everything from the
            // freshly-restored database.
            val events = eventRepository.getRemindableEvents()
            events.forEach { notificationScheduler.reschedule(it) }
        }
        onResult(result.isSuccess, result.exceptionOrNull()?.message)
    }
}
