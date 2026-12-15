package com.wishbell.app

import android.app.Application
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
