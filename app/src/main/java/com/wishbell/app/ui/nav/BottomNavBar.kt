package com.wishbell.app.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.wishbell.app.R

private val items = listOf(
    BottomNavItem(Destinations.HOME, R.string.nav_home, Icons.Filled.Home),
    BottomNavItem(Destinations.EVENTS, R.string.nav_events, Icons.Filled.CardGiftcard),
    BottomNavItem(Destinations.CALENDAR, R.string.nav_calendar, Icons.Filled.CalendarMonth),
    BottomNavItem(Destinations.WISHES, R.string.nav_wishes, Icons.Filled.Favorite),
    BottomNavItem(Destinations.SETTINGS, R.string.nav_settings, Icons.Filled.Settings)
)

@Composable
fun WishBellBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination

    NavigationBar {
        items.forEach { item ->
            val selected = currentRoute?.hierarchy?.any { it.route == item.route } == true
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (!selected) {
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(stringResourceCompat(item.labelRes)) }
            )
        }
    }
}

@Composable
private fun stringResourceCompat(resId: Int): String = androidx.compose.ui.res.stringResource(id = resId)
