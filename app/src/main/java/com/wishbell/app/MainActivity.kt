package com.wishbell.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.wishbell.app.data.model.AppLanguage
import com.wishbell.app.ui.common.WishBellViewModelFactory
import com.wishbell.app.ui.nav.WishBellNavHost
import com.wishbell.app.ui.theme.WishBellTheme
import com.wishbell.app.util.LocaleHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_NAVIGATE_EVENT_ID = "extra_navigate_event_id"
        const val EXTRA_NAVIGATE_FOCUS_WISH = "extra_navigate_focus_wish"
    }

    override fun attachBaseContext(newBase: Context) {
        // One small synchronous read of the saved language so the very
        // first frame already renders in the right locale (no flash of the
        // wrong language before an async preference load completes).
        val language = runBlocking {
            com.wishbell.app.data.prefs.UserPreferences(newBase).language.first()
        }
        super.attachBaseContext(LocaleHelper.wrap(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        val container = WishBellApp.from(this).container

        var startEventId = intent.getLongExtra(EXTRA_NAVIGATE_EVENT_ID, -1L)
        var startFocusWish = intent.getBooleanExtra(EXTRA_NAVIGATE_FOCUS_WISH, false)

        setContent {
            val themeMode by container.userPreferences.themeMode.collectAsState(
                initial = com.wishbell.app.data.model.ThemeMode.SYSTEM
            )
            var requestedPermission by remember { mutableStateOf(false) }
            val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { /* no-op: app works fully without this, it just won't show reminders */ }

            LaunchedEffect(Unit) {
                if (!requestedPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestedPermission = true
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity, Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            WishBellTheme(themeMode = themeMode) {
                WishBellNavHost(
                    factory = WishBellViewModelFactory(container),
                    startEventId = startEventId.takeIf { it >= 0 },
                    startFocusWish = startFocusWish
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recreate()
    }
}
