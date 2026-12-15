package com.wishbell.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import java.util.UUID

/**
 * Seeds a real image into the device/emulator's MediaStore and returns a
 * genuine `content://` Uri for it - the same kind of Uri the system Photo
 * Picker hands back after a user selects an image. Using this instead of a
 * local file:// path or a mocked Uri means PhotoManager.importPhoto is
 * exercised against the exact access pattern (ContentResolver.openInputStream
 * on a MediaStore content Uri) that real photo selection produces, on a real
 * running emulator.
 */
object TestImages {

    fun seed(context: Context, widthPx: Int = 60, heightPx: Int = 40, argbColor: Int = 0xFF3388CC.toInt()): Uri {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(argbColor)
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "wishbell_test_${UUID.randomUUID()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("MediaStore insert failed - cannot seed test image")
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
        } ?: error("Could not open output stream for seeded test image $uri")
        bitmap.recycle()
        return uri
    }

    /** A Uri that cannot resolve to any real content - simulates a corrupt,
     * revoked, or otherwise unreadable image source without touching the
     * real MediaStore. */
    fun invalidUri(): Uri = Uri.parse("content://com.wishbell.app.test.nonexistent/does_not_exist/${UUID.randomUUID()}")

    fun delete(context: Context, uri: Uri) {
        runCatching { context.contentResolver.delete(uri, null, null) }
    }
}
