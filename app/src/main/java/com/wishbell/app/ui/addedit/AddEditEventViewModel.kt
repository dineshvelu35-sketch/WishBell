package com.wishbell.app.ui.addedit

import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wishbell.app.R
import com.wishbell.app.data.db.CategoryEntity
import com.wishbell.app.data.db.EventEntity
import com.wishbell.app.data.model.EventType
import com.wishbell.app.data.model.Recurrence
import com.wishbell.app.data.prefs.UserPreferences
import com.wishbell.app.data.repo.EventRepository
import com.wishbell.app.notifications.NotificationScheduler
import com.wishbell.app.photo.PhotoManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AddEditFormState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val name: String = "",
    val type: EventType = EventType.BIRTHDAY,
    val date: LocalDate = LocalDate.now(),
    val rememberYear: Boolean = true,
    val recurrence: Recurrence = Recurrence.YEARLY,
    val categories: List<CategoryEntity> = emptyList(),
    val selectedCategoryId: Long? = null,
    val photoPath: String? = null,
    val notes: String = "",
    val giftIdeas: String = "",
    val isFavourite: Boolean = false,
    val remindersEnabled: Boolean = true,
    val reminderOffsets: Set<Int> = setOf(0),
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    // String-resource IDs rather than resolved text: ViewModel code isn't a
    // @Composable context, so these are resolved with stringResource()/
    // context.getString() at the UI layer, where the current locale is known.
    @StringRes val nameError: Int? = null,
    val saved: Boolean = false,
    // Set when a photo pick fails to import (corrupt/unsupported image,
    // revoked read access, etc.) so the UI can tell the user instead of
    // silently doing nothing, which previously looked exactly like "the
    // selected photo is not displayed". Cleared once shown (see
    // AddEditEventScreen's LaunchedEffect on this field).
    @StringRes val photoError: Int? = null
)

private const val TAG = "WishBellPhoto"

class AddEditEventViewModel(
    private val repository: EventRepository,
    private val photoManager: PhotoManager,
    private val notificationScheduler: NotificationScheduler,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(AddEditFormState())
    val state: StateFlow<AddEditFormState> = _state.asStateFlow()

    private var loadedEventId: Long? = null
    private var originalEvent: EventEntity? = null

    fun load(eventId: Long) {
        if (loadedEventId == eventId) return
        loadedEventId = eventId
        viewModelScope.launch {
            val categories = repository.observeCategories().first()
            val (defaultHour, defaultMinute) = userPreferences.defaultReminderTime.first()

            if (eventId < 0) {
                _state.value = AddEditFormState(
                    isLoading = false,
                    isNew = true,
                    categories = categories,
                    selectedCategoryId = categories.firstOrNull()?.id,
                    reminderHour = defaultHour,
                    reminderMinute = defaultMinute
                )
                return@launch
            }

            val event = repository.getEvent(eventId)
            if (event == null) {
                _state.value = AddEditFormState(isLoading = false, isNew = true, categories = categories)
                return@launch
            }
            originalEvent = event
            _state.value = AddEditFormState(
                isLoading = false,
                isNew = false,
                name = event.name,
                type = event.type,
                date = LocalDate.of(event.eventYear ?: LocalDate.now().year, event.eventMonth, event.eventDay),
                rememberYear = event.eventYear != null,
                recurrence = event.recurrence,
                categories = categories,
                selectedCategoryId = event.categoryId,
                photoPath = event.photoPath,
                notes = event.notes.orEmpty(),
                giftIdeas = event.giftIdeas.orEmpty(),
                isFavourite = event.isFavourite,
                remindersEnabled = event.remindersEnabled,
                reminderOffsets = event.reminderDaysBefore.toSet().ifEmpty { setOf(0) },
                reminderHour = event.reminderHour,
                reminderMinute = event.reminderMinute
            )
        }
    }

    fun onNameChange(value: String) = update { it.copy(name = value, nameError = null) }
    fun onTypeChange(type: EventType) = update {
        val defaultRecurrence = if (type == EventType.CUSTOM) it.recurrence else Recurrence.YEARLY
        it.copy(type = type, recurrence = defaultRecurrence)
    }
    fun onDateChange(date: LocalDate) = update { it.copy(date = date) }
    fun onRememberYearChange(remember: Boolean) = update { it.copy(rememberYear = remember) }
    fun onRecurrenceChange(recurrence: Recurrence) = update { it.copy(recurrence = recurrence) }
    fun onCategorySelected(id: Long) = update { it.copy(selectedCategoryId = id) }
    fun onNotesChange(value: String) = update { it.copy(notes = value) }
    fun onGiftIdeasChange(value: String) = update { it.copy(giftIdeas = value) }
    fun onToggleFavourite() = update { it.copy(isFavourite = !it.isFavourite) }
    fun onRemindersEnabledChange(enabled: Boolean) = update { it.copy(remindersEnabled = enabled) }
    fun onReminderTimeChange(hour: Int, minute: Int) = update { it.copy(reminderHour = hour, reminderMinute = minute) }

    fun onToggleOffset(offsetDays: Int) = update {
        val current = it.reminderOffsets.toMutableSet()
        if (current.contains(offsetDays)) current.remove(offsetDays) else current.add(offsetDays)
        it.copy(reminderOffsets = current.ifEmpty { setOf(0) })
    }

    fun addCategory(name: String, colorHex: String) {
        viewModelScope.launch {
            val newId = repository.addCategory(
                CategoryEntity(name = name, colorHex = colorHex, iconKey = "default", sortOrder = _state.value.categories.size)
            )
            val refreshed = repository.observeCategories().first()
            update { it.copy(categories = refreshed, selectedCategoryId = newId) }
        }
    }

    fun onPhotoPicked(uri: Uri) {
        Log.d(TAG, "onPhotoPicked: uri=$uri")
        viewModelScope.launch {
            val newPath = photoManager.importPhoto(uri)
            if (newPath == null) {
                Log.e(TAG, "onPhotoPicked: import failed for uri=$uri, surfacing error to user")
                update { it.copy(photoError = R.string.photo_import_error) }
                return@launch
            }
            val oldPath = _state.value.photoPath
            update { it.copy(photoPath = newPath, photoError = null) }
            if (oldPath != null && oldPath != newPath) photoManager.deletePhoto(oldPath)
            Log.d(TAG, "onPhotoPicked: state updated, photoPath=$newPath (old=$oldPath)")
        }
    }

    fun onRemovePhoto() {
        val oldPath = _state.value.photoPath
        Log.d(TAG, "onRemovePhoto: removing photoPath=$oldPath")
        update { it.copy(photoPath = null, photoError = null) }
        photoManager.deletePhoto(oldPath)
    }

    fun onPhotoErrorShown() = update { it.copy(photoError = null) }

    fun save() {
        val current = _state.value
        if (current.name.isBlank()) {
            update { it.copy(nameError = R.string.addedit_name_required_error) }
            return
        }
        viewModelScope.launch {
            val entity = EventEntity(
                id = loadedEventId?.takeIf { it >= 0 } ?: 0,
                name = current.name.trim(),
                type = current.type,
                eventMonth = current.date.monthValue,
                eventDay = current.date.dayOfMonth,
                eventYear = if (current.rememberYear) current.date.year else null,
                recurrence = current.recurrence,
                reminderDaysBefore = current.reminderOffsets.toList(),
                reminderHour = current.reminderHour,
                reminderMinute = current.reminderMinute,
                remindersEnabled = current.remindersEnabled,
                notes = current.notes.trim().ifBlank { null },
                giftIdeas = current.giftIdeas.trim().ifBlank { null },
                isFavourite = current.isFavourite,
                categoryId = current.selectedCategoryId,
                photoPath = current.photoPath,
                notifiedOccurrenceKeys = originalEvent?.notifiedOccurrenceKeys ?: emptyList()
            )
            val newId = repository.saveEvent(entity)
            notificationScheduler.reschedule(entity.copy(id = newId))
            com.wishbell.app.widget.WidgetUpdater.refresh(photoManager.appContext)
            update { it.copy(saved = true) }
        }
    }

    fun deleteCurrentEvent(onDeleted: () -> Unit) {
        val id = loadedEventId ?: return
        if (id < 0) return
        viewModelScope.launch {
            notificationScheduler.cancelAll(id)
            photoManager.deletePhoto(_state.value.photoPath)
            repository.deleteEventById(id)
            onDeleted()
        }
    }

    private inline fun update(block: (AddEditFormState) -> AddEditFormState) {
        _state.value = block(_state.value)
    }
}
