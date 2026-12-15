package com.wishbell.app.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Owns every photo WishBell ever touches. Photos are never referenced by
 * their original content:// URI (those can be revoked by the OS/picker at
 * any time) — instead each picked photo is immediately copied, compressed,
 * and stored in this app's private files directory, so it survives picker
 * permission revocation, app restarts, and device reboots.
 */
class PhotoManager(private val context: Context) {

    /** Read-only escape hatch for callers (e.g. widget refresh) that need an
     * application Context and don't otherwise hold one. */
    val appContext: Context get() = context.applicationContext

    private val photosDir: File by lazy {
        File(context.filesDir, "photos").apply { mkdirs() }
    }

    companion object {
        private const val MAX_DIMENSION_PX = 1280
        private const val JPEG_QUALITY = 85
    }

    /** Copies, downsamples, and compresses the image at [sourceUri] into
     * private storage. Returns the absolute file path on success, or null if
     * the source could not be read (permission denied, file missing, or a
     * corrupt/unsupported image) — callers should treat null as "keep
     * whatever photo (or lack of one) the event already had". */
    suspend fun importPhoto(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeDownsampledBitmap(sourceUri) ?: return@withContext null
            val outFile = File(photosDir, "${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            bitmap.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    /** Deletes the photo file at [path], if any. Safe to call with null or a
     * path that no longer exists. */
    fun deletePhoto(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }

    /** Loads a previously imported photo for display. Returns null if the
     * file is missing or corrupted (deleted externally, restore from a
     * backup that didn't include photos, etc.) so the UI can fall back to a
     * category illustration instead of crashing. */
    fun loadBitmap(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val file = File(path)
            if (!file.exists()) return null
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    fun exists(path: String?): Boolean = !path.isNullOrBlank() && File(path).exists()

    fun photosDirectory(): File = photosDir

    private fun decodeDownsampledBitmap(uri: Uri): Bitmap? {
        val resolver = context.contentResolver

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_DIMENSION_PX || bounds.outHeight / sampleSize > MAX_DIMENSION_PX) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }
}
