package com.wishbell.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.wishbell.app.data.model.ThemeMode

private val WishBellLightColors = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightOnAccent,
    secondary = LightAccent,
    onSecondary = LightOnAccent,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurface,
    onSurfaceVariant = LightOnSurface,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = ErrorLight
)

private val WishBellDarkColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkOnAccent,
    secondary = DarkAccent,
    onSecondary = DarkOnAccent,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkOnSurface,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = ErrorDark
)

/**
 * The single source of color/typography/shape truth for every screen.
 * Screens must always read colors from `MaterialTheme.colorScheme.*` (never
 * a hardcoded hex) so this one switch is all that's needed to keep light,
 * dark, and "follow system" fully consistent everywhere.
 */
@Composable
fun WishBellTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDarkTheme) WishBellDarkColors else WishBellLightColors

    // Tamil needs extra line-height to avoid clipping tall vowel signs
    // (see Type.kt) - reacts live to a language switch since
    // LocalConfiguration updates immediately when the per-app locale changes.
    val isTamil = LocalConfiguration.current.locales[0].language == "ta"
    val typography = if (isTamil) WishBellTypographyTamil else WishBellTypography

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = WishBellShapes,
        content = content
    )
}
