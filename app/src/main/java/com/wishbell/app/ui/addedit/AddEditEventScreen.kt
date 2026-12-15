package com.wishbell.app.ui.addedit

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wishbell.app.R
import com.wishbell.app.data.model.EventType
import com.wishbell.app.data.model.Recurrence
import com.wishbell.app.ui.common.ConfirmDialog
import com.wishbell.app.ui.common.EventAvatar
import com.wishbell.app.ui.common.displayName
import com.wishbell.app.ui.common.iconForEventType
import com.wishbell.app.ui.common.parseHexColor
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEventScreen(
    viewModel: AddEditEventViewModel,
    eventId: Long,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    LaunchedEffect(eventId) { viewModel.load(eventId) }
    val state by viewModel.state.collectAsState()

    LaunchedEffect(state.saved) { if (state.saved) onDone() }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showAddCategory by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri)
    }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.photoError) {
        val messageRes = state.photoError
        if (messageRes != null) {
            snackbarHostState.showSnackbar(context.getString(messageRes))
            viewModel.onPhotoErrorShown()
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (state.isNew) stringResource(R.string.addedit_title_add) else stringResource(R.string.addedit_title_edit)) },
                navigationIcon = {
                    IconButton(onClick = onCancel) { Icon(Icons.Filled.ArrowBack, contentDescription = stringResource(R.string.common_cancel)) }
                },
                actions = {
                    IconButton(onClick = viewModel::onToggleFavourite) {
                        Icon(
                            if (state.isFavourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favourite),
                            tint = if (state.isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!state.isNew) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.common_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    IconButton(onClick = viewModel::save) {
                        Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.cd_save))
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Photo
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EventAvatar(
                    photoPath = state.photoPath,
                    categoryColor = MaterialTheme.colorScheme.primary,
                    fallbackIcon = iconForEventType(state.type),
                    size = 72.dp
                )
                Column {
                    TextButton(onClick = {
                        photoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  " + stringResource(if (state.photoPath == null) R.string.addedit_add_photo else R.string.addedit_replace_photo))
                    }
                    if (state.photoPath != null) {
                        TextButton(onClick = viewModel::onRemovePhoto) { Text(stringResource(R.string.addedit_remove_photo)) }
                    }
                }
            }

            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(R.string.addedit_name_label)) },
                isError = state.nameError != null,
                supportingText = { state.nameError?.let { Text(stringResource(it)) } },
                // Outlined fields have no fill by default, so with the
                // Scaffold now transparent (for the celebration background)
                // this keeps form inputs themselves solid and readable.
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.addedit_type_label), style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                EventType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = state.type == type,
                        onClick = { viewModel.onTypeChange(type) },
                        shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index, EventType.entries.size)
                    ) {
                        Text(type.displayName())
                    }
                }
            }

            Text(stringResource(R.string.addedit_date_label), style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = { showDatePicker = true }) {
                    Text(state.date.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")))
                }
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = state.rememberYear, onCheckedChange = viewModel::onRememberYearChange)
                Text(stringResource(R.string.addedit_remember_year), style = MaterialTheme.typography.bodySmall)
            }

            Text(stringResource(R.string.addedit_repeats_label), style = MaterialTheme.typography.labelLarge)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                Recurrence.entries.forEachIndexed { index, recurrence ->
                    SegmentedButton(
                        selected = state.recurrence == recurrence,
                        onClick = { viewModel.onRecurrenceChange(recurrence) },
                        shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index, Recurrence.entries.size)
                    ) {
                        Text(recurrence.displayName())
                    }
                }
            }

            Text(stringResource(R.string.addedit_category_label), style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.categories, key = { it.id }) { category ->
                    FilterChip(
                        selected = state.selectedCategoryId == category.id,
                        onClick = { viewModel.onCategorySelected(category.id) },
                        label = { Text(category.name) }
                    )
                }
                item {
                    FilterChip(selected = false, onClick = { showAddCategory = true }, label = { Text(stringResource(R.string.addedit_new_category_chip)) })
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.addedit_reminders_label), style = MaterialTheme.typography.labelLarge)
                Switch(checked = state.remindersEnabled, onCheckedChange = viewModel::onRemindersEnabledChange)
            }
            if (state.remindersEnabled) {
                // Built in this (composable) scope, not inside the LazyRow
                // content lambda below: LazyListScope's builder body isn't
                // itself a @Composable context, so stringResource() can only
                // be called here and passed in as plain data.
                val offsetOptions = listOf(
                    0 to stringResource(R.string.offset_on_day),
                    1 to stringResource(R.string.offset_1_day_before),
                    3 to stringResource(R.string.offset_3_days_before),
                    7 to stringResource(R.string.offset_7_days_before)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(offsetOptions, key = { it.first }) { (days, label) ->
                        FilterChip(
                            selected = state.reminderOffsets.contains(days),
                            onClick = { viewModel.onToggleOffset(days) },
                            label = { Text(label) }
                        )
                    }
                }
                TextButton(onClick = { showTimePicker = true }) {
                    Text(stringResource(R.string.addedit_reminder_time, "%02d:%02d".format(state.reminderHour, state.reminderMinute)))
                }
            }

            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::onNotesChange,
                label = { Text(stringResource(R.string.addedit_notes_label)) },
                minLines = 2,
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.giftIdeas,
                onValueChange = viewModel::onGiftIdeasChange,
                label = { Text(stringResource(R.string.addedit_gift_ideas_label)) },
                minLines = 2,
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDatePicker) {
        val initialMillis = state.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val picked = java.time.Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.onDateChange(picked)
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.common_cancel)) } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(initialHour = state.reminderHour, initialMinute = state.reminderMinute, is24Hour = false)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.onReminderTimeChange(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.common_cancel)) } },
            text = { TimePicker(state = timeState) }
        )
    }

    if (showAddCategory) {
        AddCategoryDialog(
            onConfirm = { name, color ->
                viewModel.addCategory(name, color)
                showAddCategory = false
            },
            onDismiss = { showAddCategory = false }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.addedit_delete_event_title),
            message = stringResource(R.string.event_delete_message),
            confirmLabel = stringResource(R.string.common_delete),
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteCurrentEvent(onDone)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
private fun AddCategoryDialog(onConfirm: (String, String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val colorOptions = listOf("#507F88", "#22B8D6", "#B98A5E", "#8A8F99", "#C65D5D", "#6B8E4E")
    var selectedColor by remember { mutableStateOf(colorOptions.first()) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.addedit_new_category_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.common_name)) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    colorOptions.forEach { hex ->
                        Row {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .padding(2.dp)
                                    .background(parseHexColor(hex), androidx.compose.foundation.shape.CircleShape)
                                    .then(
                                        if (selectedColor == hex)
                                            Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, androidx.compose.foundation.shape.CircleShape)
                                        else Modifier
                                    )
                                    .clickable { selectedColor = hex }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name.trim(), selectedColor) }) { Text(stringResource(R.string.common_add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}
