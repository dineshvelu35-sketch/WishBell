package com.wishbell.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

/** Call after any event create/edit/delete so the home-screen countdown
 * widget never shows stale data until its next periodic refresh. */
object WidgetUpdater {
    suspend fun refresh(context: Context) {
        CountdownWidget().updateAll(context)
    }
}
