package com.wishbell.app.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wishbell.app.R
import com.wishbell.app.data.model.EventType
import com.wishbell.app.data.model.Recurrence
import com.wishbell.app.data.model.ThemeMode

/** Localized display labels for enums shown directly in the UI (segmented
 * buttons, etc). Previously these were derived from the enum's English
 * constant name (e.g. `type.name.lowercase().replaceFirstChar{...}`), which
 * never changed with the selected app language - part of the "incomplete
 * translation" bug report. */
@Composable
fun EventType.displayName(): String = when (this) {
    EventType.BIRTHDAY -> stringResource(R.string.event_type_birthday)
    EventType.ANNIVERSARY -> stringResource(R.string.event_type_anniversary)
    EventType.CUSTOM -> stringResource(R.string.event_type_custom)
}

@Composable
fun Recurrence.displayName(): String = when (this) {
    Recurrence.ONCE -> stringResource(R.string.recurrence_once)
    Recurrence.MONTHLY -> stringResource(R.string.recurrence_monthly)
    Recurrence.YEARLY -> stringResource(R.string.recurrence_yearly)
}

@Composable
fun ThemeMode.displayName(): String = when (this) {
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
}
