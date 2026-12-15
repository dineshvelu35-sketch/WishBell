package com.wishbell.app.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wishbell.app.ui.addedit.AddEditEventScreen
import com.wishbell.app.ui.addedit.AddEditEventViewModel
import com.wishbell.app.ui.calendar.CalendarScreen
import com.wishbell.app.ui.calendar.CalendarViewModel
import com.wishbell.app.ui.celebration.CelebrationScreen
import com.wishbell.app.ui.celebration.CelebrationViewModel
import com.wishbell.app.ui.common.CelebrationBackground
import com.wishbell.app.ui.common.WishBellViewModelFactory
import com.wishbell.app.ui.events.EventsScreen
import com.wishbell.app.ui.events.EventsViewModel
import com.wishbell.app.ui.home.HomeScreen
import com.wishbell.app.ui.home.HomeViewModel
import com.wishbell.app.ui.settings.SettingsScreen
import com.wishbell.app.ui.settings.SettingsViewModel
import com.wishbell.app.ui.wishes.WishesScreen
import com.wishbell.app.ui.wishes.WishesViewModel

@Composable
fun WishBellNavHost(
    factory: WishBellViewModelFactory,
    startEventId: Long? = null,
    startFocusWish: Boolean = false
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination

    val topLevelRoutes = setOf(Destinations.HOME, Destinations.EVENTS, Destinations.CALENDAR, Destinations.WISHES, Destinations.SETTINGS)
    val showBottomBar = currentRoute?.hierarchy?.any { it.route in topLevelRoutes } == true &&
        currentRoute.route in topLevelRoutes

    // The scattered-emoji backdrop lives once here, behind every screen's
    // Scaffold (each of which sets containerColor = Transparent so this
    // shows through). The Celebration screen paints its own full-bleed
    // photo or gradient over the whole screen regardless, so it is
    // unaffected either way.
    Box(modifier = Modifier.fillMaxSize()) {
        CelebrationBackground()

        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { if (showBottomBar) WishBellBottomBar(navController) }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = Destinations.HOME,
                modifier = Modifier.padding(padding)
            ) {
                composable(Destinations.HOME) {
                    val vm: HomeViewModel = viewModel(factory = factory)
                    HomeScreen(
                        viewModel = vm,
                        onEventClick = { id -> navController.navigate(Destinations.celebrationRoute(id)) },
                        onAddEvent = { navController.navigate(Destinations.addEditRoute()) }
                    )
                }
                composable(Destinations.EVENTS) {
                    val vm: EventsViewModel = viewModel(factory = factory)
                    EventsScreen(
                        viewModel = vm,
                        onEventClick = { id -> navController.navigate(Destinations.celebrationRoute(id)) },
                        onEditEvent = { id -> navController.navigate(Destinations.addEditRoute(id)) },
                        onAddEvent = { navController.navigate(Destinations.addEditRoute()) }
                    )
                }
                composable(Destinations.CALENDAR) {
                    val vm: CalendarViewModel = viewModel(factory = factory)
                    CalendarScreen(
                        viewModel = vm,
                        onEventClick = { id -> navController.navigate(Destinations.celebrationRoute(id)) },
                        onAddEvent = { navController.navigate(Destinations.addEditRoute()) }
                    )
                }
                composable(Destinations.WISHES) {
                    val vm: WishesViewModel = viewModel(factory = factory)
                    WishesScreen(
                        viewModel = vm,
                        onOpenCelebration = { id -> navController.navigate(Destinations.celebrationRoute(id, focusWish = true)) }
                    )
                }
                composable(Destinations.SETTINGS) {
                    val vm: SettingsViewModel = viewModel(factory = factory)
                    SettingsScreen(viewModel = vm)
                }
                composable(
                    route = Destinations.ADD_EDIT_EVENT_PATTERN,
                    arguments = listOf(navArgument(Destinations.ARG_EVENT_ID) { type = NavType.LongType })
                ) { entry ->
                    val eventId = entry.arguments?.getLong(Destinations.ARG_EVENT_ID) ?: Destinations.NEW_EVENT_ID
                    val vm: AddEditEventViewModel = viewModel(factory = factory)
                    AddEditEventScreen(
                        viewModel = vm,
                        eventId = eventId,
                        onDone = { navController.popBackStack() },
                        onCancel = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Destinations.CELEBRATION_PATTERN,
                    arguments = listOf(
                        navArgument(Destinations.ARG_EVENT_ID) { type = NavType.LongType },
                        navArgument(Destinations.ARG_FOCUS_WISH) { type = NavType.BoolType; defaultValue = false }
                    )
                ) { entry ->
                    val eventId = entry.arguments?.getLong(Destinations.ARG_EVENT_ID) ?: return@composable
                    val focusWish = entry.arguments?.getBoolean(Destinations.ARG_FOCUS_WISH) ?: false
                    val vm: CelebrationViewModel = viewModel(factory = factory)
                    CelebrationScreen(
                        viewModel = vm,
                        eventId = eventId,
                        focusWish = focusWish,
                        onBack = { navController.popBackStack() },
                        onEdit = { id -> navController.navigate(Destinations.addEditRoute(id)) }
                    )
                }
            }

            // One-shot deep link from a notification tap, applied after the
            // graph is built.
            androidx.compose.runtime.LaunchedEffect(startEventId) {
                if (startEventId != null && startEventId >= 0) {
                    navController.navigate(Destinations.celebrationRoute(startEventId, startFocusWish))
                }
            }
        }
    }
}
