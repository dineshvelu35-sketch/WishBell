package com.wishbell.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.wishbell.app.data.db.DefaultCategories
import com.wishbell.app.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WishBellApp : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)

        // WishBell is English-only: force this unconditionally on every
        // launch (not just once) so an install that previously switched to
        // Tamil, under an older version of the app, is reset back to
        // English rather than keeping whatever locale was last applied.
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"))

        appScope.launch {
            // Defensive: guarantee default categories exist even if the DB
            // onCreate callback was skipped (e.g. DB already existed from a
            // restored backup taken before categories existed).
            container.eventRepository.ensureDefaultCategories { DefaultCategories.seed(applicationContext) }

            // Safe to call unconditionally: a no-op once categories are
            // already in English (see resetBuiltInCategoriesToEnglish).
            container.eventRepository.resetBuiltInCategoriesToEnglish(
                mapOf(
                    "family" to applicationContext.getString(R.string.category_family),
                    "friends" to applicationContext.getString(R.string.category_friends),
                    "work" to applicationContext.getString(R.string.category_work),
                    "other" to applicationContext.getString(R.string.category_other)
                )
            )
        }
    }

    companion object {
        fun from(context: android.content.Context): WishBellApp =
            context.applicationContext as WishBellApp
    }
}
