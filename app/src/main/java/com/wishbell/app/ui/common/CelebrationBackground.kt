package com.wishbell.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.sp

/** One emoji in the scattered backdrop: a fixed, hand-placed position
 * (fractions of the available width/height, so it scales to any screen
 * size), size and rotation. */
private data class ScatterEmoji(
    val symbol: String,
    val xFraction: Float,
    val yFraction: Float,
    val sizeSp: Int,
    val rotationDegrees: Float
)

// A fixed layout, not randomly generated at runtime, so the pattern is
// static and identical every time it's composed - no per-frame or
// per-recomposition cost, and no risk of two screens looking inconsistent.
// Covers the full [0,1] x [0,1] area so it reads the same on any screen
// size or aspect ratio, and cycles through all 7 requested emoji with
// varied sizes/rotations for a hand-scattered (not grid-like) feel.
private val ScatterPattern = listOf(
    ScatterEmoji("🎉", 0.06f, 0.04f, 34, -18f), // 🎉
    ScatterEmoji("🎂", 0.42f, 0.03f, 26, 12f),  // 🎂
    ScatterEmoji("✨", 0.80f, 0.07f, 20, -8f),        // ✨
    ScatterEmoji("🎈", 0.20f, 0.14f, 42, 20f),  // 🎈
    ScatterEmoji("🎊", 0.63f, 0.16f, 28, -25f), // 🎊
    ScatterEmoji("🎁", 0.92f, 0.19f, 24, 10f),  // 🎁
    ScatterEmoji("🥳", 0.07f, 0.27f, 24, 15f),  // 🥳
    ScatterEmoji("🎈", 0.48f, 0.29f, 18, -12f), // 🎈
    ScatterEmoji("🎉", 0.75f, 0.33f, 36, 22f),  // 🎉
    ScatterEmoji("🎂", 0.29f, 0.40f, 22, -20f), // 🎂
    ScatterEmoji("✨", 0.03f, 0.46f, 16, 6f),         // ✨
    ScatterEmoji("🎁", 0.58f, 0.44f, 30, -15f), // 🎁
    ScatterEmoji("🎊", 0.87f, 0.48f, 20, 18f),  // 🎊
    ScatterEmoji("🥳", 0.17f, 0.54f, 26, -10f), // 🥳
    ScatterEmoji("🎈", 0.68f, 0.56f, 18, 25f),  // 🎈
    ScatterEmoji("🎉", 0.39f, 0.62f, 24, -6f),  // 🎉
    ScatterEmoji("✨", 0.93f, 0.64f, 22, 14f),        // ✨
    ScatterEmoji("🎂", 0.09f, 0.70f, 28, -22f), // 🎂
    ScatterEmoji("🎁", 0.51f, 0.74f, 18, 8f),   // 🎁
    ScatterEmoji("🎊", 0.77f, 0.78f, 34, -16f), // 🎊
    ScatterEmoji("🥳", 0.27f, 0.84f, 20, 20f),  // 🥳
    ScatterEmoji("🎈", 0.61f, 0.88f, 26, -9f),  // 🎈
    ScatterEmoji("🎉", 0.04f, 0.92f, 18, 14f),  // 🎉
    ScatterEmoji("✨", 0.86f, 0.94f, 24, -19f)        // ✨
)

/**
 * A static, lightweight backdrop of scattered celebration emoji
 * (🎉🎂🎁🎈✨🎊🥳) at varied sizes and rotations, matching the reference UI.
 * Drawn once per screen as a fixed background - it does not scroll or
 * animate - and left faint (10-15% opacity in light theme, 15-20% in dark)
 * so it never competes with real content.
 *
 * This composable only ever draws a background: it does not accept a
 * content slot. A screen using it must set its own `Scaffold`'s
 * `containerColor` to `Color.Transparent` so this shows through (Scaffold
 * otherwise paints its own opaque background on top of it), and everything
 * else - Cards, dialogs, text fields, the bottom navigation bar, a
 * full-screen birthday photo - already paints its own opaque surface and
 * is completely unaffected by what sits behind it.
 */
@Composable
fun CelebrationBackground(modifier: Modifier = Modifier) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val isDarkTheme = backgroundColor.luminance() < 0.5f
    val patternAlpha = if (isDarkTheme) 0.18f else 0.12f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        ScatterPattern.forEach { emoji ->
            Text(
                text = emoji.symbol,
                fontSize = emoji.sizeSp.sp,
                modifier = Modifier
                    .offset(x = maxWidth * emoji.xFraction, y = maxHeight * emoji.yFraction)
                    .rotate(emoji.rotationDegrees)
                    .alpha(patternAlpha)
            )
        }
    }
}
