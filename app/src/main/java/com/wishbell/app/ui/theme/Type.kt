package com.wishbell.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Serif headings per spec; readable sans-serif body text.
private val HeadingFont = FontFamily.Serif
private val BodyFont = FontFamily.Default

// Tamil vowel signs/matras extend further above and below the baseline than
// Latin text does, so the English-tuned lineHeights below are too tight for
// Tamil - full-height glyphs like ொ/ௌ/ஜ் get clipped top/bottom. Scaling
// every lineHeight up ~28% (fontSize is unchanged) gives Tamil the vertical
// room it needs without touching English's existing look at all.
private const val TAMIL_LINE_HEIGHT_SCALE = 1.28f

private fun typographyFor(lineHeightScale: Float) = Typography(
    displayLarge = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp * lineHeightScale),
    displayMedium = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp * lineHeightScale),
    headlineLarge = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 32.sp * lineHeightScale),
    headlineMedium = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp * lineHeightScale),
    titleLarge = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp * lineHeightScale),
    titleMedium = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 22.sp * lineHeightScale),
    titleSmall = TextStyle(fontFamily = HeadingFont, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp * lineHeightScale),
    bodyLarge = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp * lineHeightScale),
    bodyMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp * lineHeightScale),
    bodySmall = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp * lineHeightScale),
    labelLarge = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp * lineHeightScale),
    labelMedium = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp * lineHeightScale),
    labelSmall = TextStyle(fontFamily = BodyFont, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp * lineHeightScale)
)

val WishBellTypography = typographyFor(lineHeightScale = 1f)
val WishBellTypographyTamil = typographyFor(lineHeightScale = TAMIL_LINE_HEIGHT_SCALE)
