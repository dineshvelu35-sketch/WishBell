package com.wishbell.app.ui.common

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wishbell.app.R
import com.wishbell.app.data.model.EventType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "WishBellPhoto"

/** Decodes a private-storage photo file for display, falling back to null
 * (never throws) if the file is missing, deleted, or corrupted.
 *
 * Uses [produceState] rather than mutating a second, separately-remembered
 * MutableState from inside a `remember(key) {}` calculation block (the
 * previous implementation): writing state from within `remember`'s
 * calculation lambda is not a supported pattern and the decode ran
 * synchronously on the composing (main) thread. produceState re-runs its
 * coroutine whenever [photoPath] changes, decodes off the main thread via
 * Dispatchers.IO, and is cancelled/restarted cleanly on every new path -
 * including when a photo is replaced, so the previous image is never shown
 * after the key has changed ("stale image" after Replace Photo). */
@Composable
fun rememberEventBitmap(photoPath: String?): Bitmap? {
    val state = produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = if (photoPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching {
                    val f = File(photoPath)
                    if (!f.exists()) {
                        Log.w(TAG, "rememberEventBitmap: file does not exist: $photoPath")
                        return@runCatching null
                    }
                    BitmapFactory.decodeFile(f.absolutePath).also { decoded ->
                        if (decoded == null) {
                            Log.e(TAG, "rememberEventBitmap: decodeFile returned null for $photoPath (corrupt or unsupported image)")
                        }
                    }
                }.onFailure { e ->
                    Log.e(TAG, "rememberEventBitmap: exception decoding $photoPath", e)
                }.getOrNull()
            }
        }
    }
    return state.value
}

fun iconForEventType(type: EventType): ImageVector = when (type) {
    EventType.BIRTHDAY -> Icons.Filled.Cake
    EventType.ANNIVERSARY -> Icons.Filled.FavoriteBorder
    EventType.CUSTOM -> Icons.Filled.Star
}

fun iconForCategory(iconKey: String): ImageVector = when (iconKey) {
    "family" -> Icons.Filled.Groups
    "friends" -> Icons.Filled.Person
    "work" -> Icons.Filled.Work
    else -> Icons.Filled.Star
}

/** A circular avatar: shows the event's photo when available, otherwise a
 * category-tinted illustration icon. Never crashes on a missing/corrupt
 * photo file. */
@Composable
fun EventAvatar(
    photoPath: String?,
    categoryColor: Color,
    fallbackIcon: ImageVector,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = rememberEventBitmap(photoPath)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (bitmap == null) categoryColor.copy(alpha = 0.18f) else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape)
            )
        } else {
            Icon(fallbackIcon, contentDescription = null, tint = categoryColor, modifier = Modifier.size(size * 0.5f))
        }
    }
}

/**
 * Shared "Today" / "Tomorrow" / "In N days" phrasing used by the countdown
 * badge shown on every event card, and reused for its accessibility
 * description so both stay in sync and both localize correctly.
 */
@Composable
fun countdownLabel(daysLeft: Int): String = when {
    daysLeft <= 0 -> stringResource(R.string.countdown_today)
    daysLeft == 1 -> stringResource(R.string.countdown_tomorrow)
    else -> stringResource(R.string.countdown_in_days, daysLeft)
}

@Composable
fun CountdownBadge(daysLeft: Int, modifier: Modifier = Modifier) {
    val label = countdownLabel(daysLeft)
    val color = if (daysLeft <= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        color = if (daysLeft <= 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.extraSmall,
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.clip(MaterialTheme.shapes.extraSmall)
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}

@Composable
fun EmptyState(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
