package com.wishbell.app.ui.nav

/** All navigable routes. Centralised so screens never hand-build route
 * strings and risk a typo breaking a deep link. */
object Destinations {
    const val HOME = "home"
    const val EVENTS = "events"
    const val CALENDAR = "calendar"
    const val WISHES = "wishes"
    const val SETTINGS = "settings"

    const val ADD_EDIT_EVENT = "add_edit_event"
    const val ARG_EVENT_ID = "eventId"
    const val NEW_EVENT_ID = -1L
    fun addEditRoute(eventId: Long = NEW_EVENT_ID) = "$ADD_EDIT_EVENT/$eventId"
    const val ADD_EDIT_EVENT_PATTERN = "$ADD_EDIT_EVENT/{$ARG_EVENT_ID}"

    const val CELEBRATION = "celebration"
    const val ARG_FOCUS_WISH = "focusWish"
    fun celebrationRoute(eventId: Long, focusWish: Boolean = false) = "$CELEBRATION/$eventId?$ARG_FOCUS_WISH=$focusWish"
    const val CELEBRATION_PATTERN = "$CELEBRATION/{$ARG_EVENT_ID}?$ARG_FOCUS_WISH={$ARG_FOCUS_WISH}"
}

data class BottomNavItem(val route: String, val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector)
