package com.wishbell.app.util

import android.content.Context
import android.content.res.Configuration
import com.wishbell.app.data.model.AppLanguage
import java.util.Locale

/** Per-app locale override, applied in [android.app.Activity.attachBaseContext]
 * so the chosen language (English/Tamil) takes effect without needing the
 * device's own system language changed. */
object LocaleHelper {
    fun wrap(context: Context, language: AppLanguage): Context {
        val locale = Locale(language.tag)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }
}
