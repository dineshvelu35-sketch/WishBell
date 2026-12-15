package com.wishbell.app.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "WishBellPhoto"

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
     * whatever photo (or lack of one) the event already had", and should
     * surface that failure to the user rather than silently doing nothing
     * (see AddEditEventViewModel.photoError). */
    suspend fun importPhoto(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        Log.d(TAG, "importPhoto: received uri=$sourceUri")
        try {
            val bitmap = decodeDownsampledBitmap(sourceUri)
            if (bitmap == null) {
                Log.e(TAG, "importPhoto: decode returned null for uri=$sourceUri")
                return@withContext null
            }
            val outFile = File(photosDir, "${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            bitmap.recycle()
            Log.d(TAG, "importPhoto: saved ${bitmap.width}x${bitmap.height} to ${outFile.absolutePath} (${outFile.length()} bytes)")
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "importPhoto: failed for uri=$sourceUri", e)
            null
        }
    }

    /** Deletes the photo file at [path], if any. Safe to call with null or a
     * path that no longer exists. */
    fun deletePhoto(path: String?) {
        if (path.isNullOrBlank()) return
        val deleted = runCatching { File(path).takeIf { it.exists() }?.delete() }.getOrNull()
        Log.d(TAG, "deletePhoto: path=$path deleted=$deleted")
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
        } catch (e: Exception) {
            Log.e(TAG, "loadBitmap: failed for path=$path", e)
            null
        }
    }

    fun exists(path: String?): Boolean = !path.isNullOrBlank() && File(path).exists()

    fun photosDirectory(): File = photosDir

    /** Single-pass decode via [ImageDecoder] (available unconditionally
     * since minSdk 29), downsampled to at most [MAX_DIMENSION_PX] on its
     * longest side. Replaces an earlier two-pass BitmapFactory
     * bounds-then-decode approach that opened the source [Uri]'s input
     * stream twice; ImageDecoder gets both the source's natural size and
     * the decoded bitmap from a single stream open, which is both simpler
     * and more robust against a content provider that only tolerates a
     * single read of a given Uri. */
    private fun decodeDownsampledBitmap(uri: Uri): Bitmap? {
        return try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val (width, height) = info.size.width to info.size.height
                var sampleSize = 1
                while (width / sampleSize > MAX_DIMENSION_PX || height / sampleSize > MAX_DIMENSION_PX) {
                    sampleSize *= 2
                }
                if (sampleSize > 1) {
                    decoder.setTargetSampleSize(sampleSize)
                }
                // Software allocation: callers compress/recycle this bitmap
                // on a background thread, which needs pixel access that a
                // hardware bitmap does not reliably allow.
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
            }.also { bitmap ->
                Log.d(TAG, "decodeDownsampledBitmap: decoded ${bitmap.width}x${bitmap.height} from $uri")
            }
        } catch (e: Exception) {
            // Covers: SecurityException (permission revoked), FileNotFoundException
            // (uri no longer resolvable, e.g. selection cancelled mid-flight or
            // picker grant expired), and ImageDecoder.DecodeException (corrupt or
            // unsupported image data).
            Log.e(TAG, "decodeDownsampledBitmap: failed for uri=$uri", e)
            null
        }
    }
}
