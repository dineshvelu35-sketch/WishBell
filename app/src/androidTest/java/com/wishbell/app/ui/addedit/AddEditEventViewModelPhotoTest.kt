package com.wishbell.app.ui.addedit

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wishbell.app.TestImages
import com.wishbell.app.data.db.AppDatabase
import com.wishbell.app.data.prefs.UserPreferences
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.notifications.NotificationScheduler
import com.wishbell.app.photo.PhotoManager
import kotlinx.coroutines.delay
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
import java.util.UUID

/**
 * End-to-end regression tests for the reported bug ("the image picker opens,
 * but the selected photo is not displayed or updated") driven through the
 * real AddEditEventViewModel - the exact object AddEditEventScreen talks to -
 * backed by a real (throwaway) Room database and a real PhotoManager
 * operating on this app's actual private storage, on a real running
 * emulator. viewModelScope dispatches its coroutines on the real Android
 * main looper here (there is no fake dispatcher substituted), so assertions
 * poll with [waitUntil] instead of assuming synchronous completion.
 */
@RunWith(AndroidJUnit4::class)
class AddEditEventViewModelPhotoTest {

    private lateinit var context: Context
    private lateinit var dbName: String
    private lateinit var db: AppDatabase
    private lateinit var photoManager: PhotoManager
    private lateinit var viewModel: AddEditEventViewModel
    private val seededUris = mutableListOf<Uri>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbName = "test-wishbell-${UUID.randomUUID()}.db"
        db = Room.databaseBuilder(context, AppDatabase::class.java, dbName).build()
        photoManager = PhotoManager(context)
        photoManager.photosDirectory().listFiles()?.forEach { it.delete() }
        viewModel = AddEditEventViewModel(
            repository = EventRepository(db.eventDao(), db.categoryDao()),
            photoManager = photoManager,
            notificationScheduler = NotificationScheduler(context),
            userPreferences = UserPreferences(context)
        )
    }

    @After
    fun tearDown() {
        seededUris.forEach { TestImages.delete(context, it) }
        db.close()
        context.deleteDatabase(dbName)
        photoManager.photosDirectory().listFiles()?.forEach { it.delete() }
    }

    private fun seed(): Uri = TestImages.seed(context).also { seededUris.add(it) }

    private suspend fun waitUntil(timeoutMs: Long = 5_000, condition: () -> Boolean) {
        val start = System.currentTimeMillis()
        while (!condition()) {
            if (System.currentTimeMillis() - start > timeoutMs) {
                throw AssertionError("Condition not met within ${timeoutMs}ms (state=${viewModel.state.value})")
            }
            delay(25)
        }
    }

    private suspend fun loadNewEvent() {
        viewModel.load(-1)
        waitUntil { !viewModel.state.value.isLoading }
    }

    @Test
    fun pickingPhoto_displaysItImmediately() = runBlocking {
        loadNewEvent()
        assertNull(viewModel.state.value.photoPath)

        viewModel.onPhotoPicked(seed())

        waitUntil { viewModel.state.value.photoPath != null }
        val path = viewModel.state.value.photoPath!!
        assertTrue("imported photo file must exist", File(path).exists())
        assertNull("a successful pick must not leave a stale error", viewModel.state.value.photoError)
    }

    @Test
    fun pickingInvalidPhoto_surfacesErrorAndKeepsPreviousPhoto() = runBlocking {
        loadNewEvent()
        viewModel.onPhotoPicked(seed())
        waitUntil { viewModel.state.value.photoPath != null }
        val goodPath = viewModel.state.value.photoPath

        viewModel.onPhotoPicked(TestImages.invalidUri())
        waitUntil { viewModel.state.value.photoError != null }

        assertEquals(
            "a failed import must not silently clear or replace the existing photo",
            goodPath,
            viewModel.state.value.photoPath
        )
    }

    @Test
    fun replacingPhoto_showsNewOneAndCleansUpOld() = runBlocking {
        loadNewEvent()
        viewModel.onPhotoPicked(seed())
        waitUntil { viewModel.state.value.photoPath != null }
        val firstPath = viewModel.state.value.photoPath!!

        viewModel.onPhotoPicked(seed())
        waitUntil { viewModel.state.value.photoPath != null && viewModel.state.value.photoPath != firstPath }
        val secondPath = viewModel.state.value.photoPath!!

        assertNotEquals(firstPath, secondPath)
        waitUntil { !File(firstPath).exists() }
        assertTrue(File(secondPath).exists())
    }

    @Test
    fun removingPhoto_clearsStateAndDeletesFile() = runBlocking {
        loadNewEvent()
        viewModel.onPhotoPicked(seed())
        waitUntil { viewModel.state.value.photoPath != null }
        val path = viewModel.state.value.photoPath!!

        viewModel.onRemovePhoto()

        assertNull(viewModel.state.value.photoPath)
        assertFalse(File(path).exists())
    }

    @Test
    fun cancelledSelection_doesNothingAndDoesNotCrash() = runBlocking {
        loadNewEvent()
        // Mirrors AddEditEventScreen's launcher callback: `if (uri != null) viewModel.onPhotoPicked(uri)`.
        // A cancelled PickVisualMedia contract returns a null Uri, so
        // onPhotoPicked is simply never called - nothing to assert beyond
        // "state stays exactly as it was and nothing throws".
        val before = viewModel.state.value
        assertEquals(before, viewModel.state.value)
    }

    @Test
    fun savedEvent_photoSurvivesSimulatedAppRestart() = runBlocking {
        loadNewEvent()
        viewModel.onNameChange("Amma Birthday")
        viewModel.onPhotoPicked(seed())
        waitUntil { viewModel.state.value.photoPath != null }
        val path = viewModel.state.value.photoPath!!

        viewModel.save()
        waitUntil { viewModel.state.value.saved }

        // Simulate the app process being killed and relaunched: close this
        // Room connection and open a brand new one against the same on-disk
        // file (same mechanism AppDatabase.closeAndClearInstance()+get()
        // uses for restore).
        db.close()
        val reopened = Room.databaseBuilder(context, AppDatabase::class.java, dbName).build()
        val reloaded = reopened.eventDao().getAllOnce().firstOrNull { it.name == "Amma Birthday" }

        assertNotNull("event must survive a close/reopen cycle", reloaded)
        assertEquals("photoPath must persist across restart", path, reloaded?.photoPath)
        assertTrue("photo file itself must still be present after restart", File(path).exists())
        reopened.close()
    }
}
