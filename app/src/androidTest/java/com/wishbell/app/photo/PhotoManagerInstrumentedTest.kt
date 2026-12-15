package com.wishbell.app.photo

import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wishbell.app.TestImages
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Real, on-device regression tests for the Add Photo bug report:
 * "the image picker opens, but the selected photo is not displayed or
 * updated". These exercise PhotoManager against genuine MediaStore
 * content:// Uris (the same kind the system Photo Picker returns), a real
 * app-private files directory, and real Bitmap decoding - not mocks.
 */
@RunWith(AndroidJUnit4::class)
class PhotoManagerInstrumentedTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val photoManager = PhotoManager(context)
    private val seededUris = mutableListOf<Uri>()

    @Before
    fun setUp() {
        // Start from a clean private photos directory so tests don't see
        // leftovers from a previous run on the same emulator image.
        photoManager.photosDirectory().listFiles()?.forEach { it.delete() }
    }

    @After
    fun tearDown() {
        seededUris.forEach { TestImages.delete(context, it) }
        seededUris.clear()
        photoManager.photosDirectory().listFiles()?.forEach { it.delete() }
    }

    private fun seed(): Uri = TestImages.seed(context).also { seededUris.add(it) }

    @Test
    fun importPhoto_validImage_returnsPrivatePathWithDecodableFile() = runBlocking {
        val uri = seed()

        val path = photoManager.importPhoto(uri)

        assertNotNull("importPhoto should succeed for a valid MediaStore image", path)
        val file = File(path!!)
        assertTrue("imported file should exist on disk", file.exists())
        assertTrue("imported file should live under this app's private files dir", file.absolutePath.contains(context.filesDir.absolutePath))
        val decoded = photoManager.loadBitmap(path)
        assertNotNull("the saved file should itself decode back into a bitmap", decoded)
        decoded?.recycle()
    }

    @Test
    fun importPhoto_invalidUri_returnsNullWithoutThrowing() = runBlocking {
        val result = photoManager.importPhoto(TestImages.invalidUri())
        assertNull("an unresolvable uri must fail gracefully (null), never throw", result)
    }

    @Test
    fun replacePhoto_newPathDiffersAndOldFileCanBeCleanedUp() = runBlocking {
        val firstUri = seed()
        val secondUri = seed()

        val firstPath = photoManager.importPhoto(firstUri)
        assertNotNull(firstPath)
        val secondPath = photoManager.importPhoto(secondUri)
        assertNotNull(secondPath)

        // This is the heart of "fix stale image caching when replacing
        // photos": every import must land at a brand new file path, never
        // overwrite/reuse the previous one, so a cache keyed by path (as
        // rememberEventBitmap is) can never show the old image under what
        // looks like the same key.
        assertNotEquals("replacing a photo must produce a distinct file path", firstPath, secondPath)
        assertTrue(File(firstPath!!).exists())
        assertTrue(File(secondPath!!).exists())

        // Mirrors AddEditEventViewModel.onPhotoPicked's cleanup of the old file.
        photoManager.deletePhoto(firstPath)
        assertFalse("old photo file must be removed after replacement", File(firstPath).exists())
        assertTrue("new photo file must be unaffected", File(secondPath).exists())
    }

    @Test
    fun removePhoto_deletesFileAndIsIdempotent() = runBlocking {
        val uri = seed()
        val path = photoManager.importPhoto(uri)
        assertNotNull(path)
        assertTrue(photoManager.exists(path))

        photoManager.deletePhoto(path)
        assertFalse(photoManager.exists(path))

        // Calling again (e.g. a second rapid tap on "Remove photo") must not crash.
        photoManager.deletePhoto(path)
        photoManager.deletePhoto(null)
    }

    @Test
    fun loadBitmap_missingFile_returnsNullInsteadOfCrashing() {
        val bogusPath = File(photoManager.photosDirectory(), "never-existed.jpg").absolutePath
        assertNull(photoManager.loadBitmap(bogusPath))
        assertFalse(photoManager.exists(bogusPath))
    }

    @Test
    fun importPhoto_downsamplesLargeImages() = runBlocking {
        val largeUri = TestImages.seed(context, widthPx = 4000, heightPx = 3000).also { seededUris.add(it) }
        val path = photoManager.importPhoto(largeUri)
        assertNotNull(path)
        val decoded = photoManager.loadBitmap(path)
        assertNotNull(decoded)
        assertTrue("longest side should be downsampled to at most 1280px", (decoded!!.width <= 1280) && (decoded.height <= 1280))
        decoded.recycle()
    }
}
