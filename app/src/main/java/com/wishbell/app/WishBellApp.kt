package com.wishbell.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.wishbell.app.data.db.DefaultCategories
import com.wishbell.app.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class WishBellApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)

        // Apply the saved language via the supported per-app-language API
        // before any Activity is created, so the very first frame already
        // renders in the right locale (no flash of the wrong language).
        // DataStore (not AppCompat's own locale storage) stays the single
        // source of truth; this call just syncs AppCompatDelegate to it.
        // One small synchronous read is deliberate here, same tradeoff the
        // old attachBaseContext override made.
        val savedLanguage = runBlocking { container.userPreferences.language.first() }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(savedLanguage.tag))

        // Defensive: guarantee default categories exist even if the DB
        // onCreate callback was skipped (e.g. DB already existed from a
        // restored backup taken before categories existed).
        appScope.launch {
            container.eventRepository.ensureDefaultCategories { DefaultCategories.seed(applicationContext) }
        }
    }

    companion object {
        fun from(context: android.content.Context): WishBellApp =
            context.applicationContext as WishBellApp
    }
}
