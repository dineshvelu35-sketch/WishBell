package com.wishbell.app.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.wishbell.app.AppContainer
import com.wishbell.app.ui.addedit.AddEditEventViewModel
import com.wishbell.app.ui.calendar.CalendarViewModel
import com.wishbell.app.ui.celebration.CelebrationViewModel
import com.wishbell.app.ui.events.EventsViewModel
import com.wishbell.app.ui.home.HomeViewModel
import com.wishbell.app.ui.settings.SettingsViewModel
import com.wishbell.app.ui.wishes.WishesViewModel

/** One small factory for every screen's ViewModel, all wired from the same
 * [AppContainer]. Keeps construction logic out of Composables. */
class WishBellViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        return when (modelClass) {
            HomeViewModel::class.java -> HomeViewModel(container.eventRepository) as T
            EventsViewModel::class.java -> EventsViewModel(
                container.eventRepository, container.photoManager, container.notificationScheduler
            ) as T
            CalendarViewModel::class.java -> CalendarViewModel(container.eventRepository) as T
            AddEditEventViewModel::class.java -> AddEditEventViewModel(
                container.eventRepository, container.photoManager, container.notificationScheduler, container.userPreferences
            ) as T
            CelebrationViewModel::class.java -> CelebrationViewModel(
                container.eventRepository, container.photoManager, container.userPreferences
            ) as T
            WishesViewModel::class.java -> WishesViewModel(container.eventRepository, container.userPreferences) as T
            SettingsViewModel::class.java -> SettingsViewModel(
                container.userPreferences, container.backupManager, container.eventRepository, container.notificationScheduler
            ) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
