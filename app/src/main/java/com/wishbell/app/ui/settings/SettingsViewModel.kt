package com.wishbell.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    fun setLanguage(language: AppLanguage) = viewModelScope.launch { userPreferences.setLanguage(language) }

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
