package com.wishbell.app.ui.theme

import androidx.compose.ui.graphics.Color

// ---- Light theme (from spec) ----
val LightBackground = Color(0xFFFAFAFA)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF171717)
val LightAccent = Color(0xFF507F88)
val LightBorder = Color(0xFFE5E7EB)
val LightOnAccent = Color(0xFFFFFFFF)

// ---- Dark theme (from spec) ----
val DarkBackground = Color(0xFF000000)
val DarkSurface = Color(0xFF17171C)
val DarkOnSurface = Color(0xFFF5F5F5)
val DarkAccent = Color(0xFF22B8D6)
val DarkBorder = Color(0xFF2C2C32)
// #22B8D6 is mid-bright, so a dark label reads better on it than white does.
val DarkOnAccent = Color(0xFF00242B)

// Semantic error colors (neutral choice, used consistently in both themes).
val ErrorLight = Color(0xFFBA1A1A)
val ErrorDark = Color(0xFFFFB4AB)
