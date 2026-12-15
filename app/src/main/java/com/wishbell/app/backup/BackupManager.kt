package com.wishbell.app.backup

import android.content.Context
import android.net.Uri
import androidx.sqlite.db.SimpleSQLiteQuery
import com.wishbell.app.data.db.AppDatabase
import com.wishbell.app.data.model.AppLanguage
import com.wishbell.app.data.model.ThemeMode
import com.wishbell.app.data.prefs.UserPreferences
import com.wishbell.app.photo.PhotoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.format.DateTimeFormatter
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Fully local backup/restore: everything is written to a single .zip file
 * at a location the user picks via the system file picker (Storage Access
 * Framework). Nothing is ever uploaded anywhere — WishBell has no network
 * permission at all.
 */
class BackupManager(
    private val context: Context,
    private val database: AppDatabase,
    private val userPreferences: UserPreferences,
    private val photoManager: PhotoManager
) {

    companion object {
        private const val ZIP_DB_ENTRY = "wishbell.db"
        private const val ZIP_PHOTOS_PREFIX = "photos/"
        private const val ZIP_PREFS_ENTRY = "prefs.properties"
    }

    suspend fun createBackup(destinationUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Flush the write-ahead log so the on-disk .db file alone holds
            // every committed change.
            runCatching {
                database.openHelper.writableDatabase.query(SimpleSQLiteQuery("PRAGMA wal_checkpoint(FULL)")).use { }
            }

            val dbFile = context.getDatabasePath(AppDatabase.dbFileName())
            val resolver = context.contentResolver

            resolver.openOutputStream(destinationUri)?.use { rawOut ->
                ZipOutputStream(rawOut).use { zip ->
                    if (dbFile.exists()) {
                        zip.putNextEntry(ZipEntry(ZIP_DB_ENTRY))
                        dbFile.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }

                    photoManager.photosDirectory().listFiles()?.forEach { photo ->
                        zip.putNextEntry(ZipEntry(ZIP_PHOTOS_PREFIX + photo.name))
                        photo.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }

                    zip.putNextEntry(ZipEntry(ZIP_PREFS_ENTRY))
                    zip.write(buildPrefsProperties().toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not open destination for writing"))

            userPreferences.setLastBackupTimestamp(nowIso())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreBackup(sourceUri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val tempDir = File(context.cacheDir, "restore_tmp").apply {
                deleteRecursively()
                mkdirs()
            }

            var foundDb = false
            val restoredPhotoNames = mutableListOf<String>()
            var prefsText: String? = null

            resolver.openInputStream(sourceUri)?.use { rawIn ->
                ZipInputStream(rawIn).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        when {
                            entry.name == ZIP_DB_ENTRY -> {
                                File(tempDir, ZIP_DB_ENTRY).outputStream().use { zip.copyTo(it) }
                                foundDb = true
                            }
                            entry.name.startsWith(ZIP_PHOTOS_PREFIX) && !entry.isDirectory -> {
                                val name = entry.name.removePrefix(ZIP_PHOTOS_PREFIX)
                                if (name.isNotBlank()) {
                                    val outFile = File(tempDir, "photo_$name")
                                    outFile.outputStream().use { zip.copyTo(it) }
                                    restoredPhotoNames += name
                                }
                            }
                            entry.name == ZIP_PREFS_ENTRY -> {
                                prefsText = zip.readBytes().toString(Charsets.UTF_8)
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not open backup file"))

            if (!foundDb) {
                tempDir.deleteRecursively()
                return@withContext Result.failure(IllegalStateException("This file doesn't look like a WishBell backup"))
            }

            // Swap the database file in. Close the live connection first so
            // nothing is writing to the file we're about to replace.
            AppDatabase.closeAndClearInstance()
            val liveDbFile = context.getDatabasePath(AppDatabase.dbFileName())
            liveDbFile.parentFile?.mkdirs()
            File(tempDir, ZIP_DB_ENTRY).copyTo(liveDbFile, overwrite = true)
            // Drop any stale WAL/SHM sidecars from the previous connection;
            // the restored file is a clean checkpointed snapshot.
            File(liveDbFile.path + "-wal").delete()
            File(liveDbFile.path + "-shm").delete()

            // Replace photos wholesale so the photo set matches the backup
            // exactly (avoids orphaned files from events that no longer
            // exist post-restore).
            val photosDir = photoManager.photosDirectory()
            photosDir.listFiles()?.forEach { it.delete() }
            restoredPhotoNames.forEach { name ->
                File(tempDir, "photo_$name").copyTo(File(photosDir, name), overwrite = true)
            }

            prefsText?.let { applyPrefsProperties(it) }

            tempDir.deleteRecursively()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun buildPrefsProperties(): String {
        val props = Properties()
        props.setProperty("theme_mode", userPreferences.themeMode.first().name)
        props.setProperty("language", userPreferences.language.first().tag)
        val (hour, minute) = userPreferences.defaultReminderTime.first()
        props.setProperty("default_reminder_hour", hour.toString())
        props.setProperty("default_reminder_minute", minute.toString())
        props.setProperty("show_photos_in_notifications", userPreferences.showPhotosInNotifications.first().toString())
        props.setProperty("show_photos_on_lock_screen", userPreferences.showPhotosOnLockScreen.first().toString())
        props.setProperty("widget_show_photo", userPreferences.widgetShowPhoto.first().toString())
        val writer = java.io.StringWriter()
        props.store(writer, "WishBell backup preferences")
        return writer.toString()
    }

    private suspend fun applyPrefsProperties(text: String) {
        val props = Properties()
        props.load(text.reader())

        props.getProperty("theme_mode")?.let { v ->
            runCatching { ThemeMode.valueOf(v) }.getOrNull()?.let { userPreferences.setThemeMode(it) }
        }
        props.getProperty("language")?.let { tag ->
            AppLanguage.entries.find { it.tag == tag }?.let { userPreferences.setLanguage(it) }
        }
        val hour = props.getProperty("default_reminder_hour")?.toIntOrNull()
        val minute = props.getProperty("default_reminder_minute")?.toIntOrNull()
        if (hour != null && minute != null) userPreferences.setDefaultReminderTime(hour, minute)

        props.getProperty("show_photos_in_notifications")?.toBooleanStrictOrNull()
            ?.let { userPreferences.setShowPhotosInNotifications(it) }
        props.getProperty("show_photos_on_lock_screen")?.toBooleanStrictOrNull()
            ?.let { userPreferences.setShowPhotosOnLockScreen(it) }
        props.getProperty("widget_show_photo")?.toBooleanStrictOrNull()
            ?.let { userPreferences.setWidgetShowPhoto(it) }
    }

    private fun nowIso(): String =
        java.time.LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
}
