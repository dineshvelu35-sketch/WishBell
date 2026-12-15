package com.wishbell.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePicker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wishbell.app.R
import com.wishbell.app.data.model.AppLanguage
import com.wishbell.app.data.model.ThemeMode
import com.wishbell.app.notifications.NotificationHelper
import com.wishbell.app.ui.common.displayName
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var showTimePicker by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }

    val createBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) {
            viewModel.createBackup(uri) { success, error ->
                coroutineScope.launch {
                    // Not a @Composable context, so resolve via the captured
                    // Context (LocalContext.current above) rather than
                    // stringResource().
                    val message = if (success) {
                        context.getString(R.string.settings_backup_saved)
                    } else {
                        context.getString(R.string.settings_backup_failed, error ?: context.getString(R.string.settings_backup_unknown_error))
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }
    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.restoreBackup(uri) { success, error ->
                coroutineScope.launch {
                    val message = if (success) {
                        context.getString(R.string.settings_restore_success)
                    } else {
                        context.getString(R.string.settings_restore_failed, error ?: context.getString(R.string.settings_backup_unknown_error))
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium) }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                    Text(stringResource(R.string.settings_theme_label), style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)
                            ) { Text(mode.displayName()) }
                        }
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 4.dp))
                    Text(stringResource(R.string.settings_language_label), style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppLanguage.entries.forEachIndexed { index, lang ->
                            SegmentedButton(
                                selected = state.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index, AppLanguage.entries.size)
                            ) {
                                Text(
                                    // Each language's own name is shown in its
                                    // native script regardless of the current
                                    // UI language, so the picker stays legible
                                    // to someone switching away from it.
                                    if (lang == AppLanguage.ENGLISH) stringResource(R.string.settings_language_english_name) else stringResource(R.string.settings_language_tamil_name)
                                )
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_reminders)) {
                    if (!state.exactAlarmsAllowed) {
                        Text(
                            stringResource(R.string.settings_exact_alarms_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    SettingsRow(stringResource(R.string.settings_default_reminder_time), "%02d:%02d".format(state.defaultReminderHour, state.defaultReminderMinute)) {
                        showTimePicker = true
                    }
                    SettingsSwitchRow(stringResource(R.string.settings_show_photos_in_notifications), state.showPhotosInNotifications, viewModel::setShowPhotosInNotifications)
                    SettingsSwitchRow(stringResource(R.string.settings_show_photos_lock_screen), state.showPhotosOnLockScreen, viewModel::setShowPhotosOnLockScreen)
                    SettingsSwitchRow(stringResource(R.string.settings_show_photo_widget), state.widgetShowPhoto, viewModel::setWidgetShowPhoto)
                    OutlinedButton(
                        onClick = { NotificationHelper.showTestNotification(context) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) { Text(stringResource(R.string.settings_test_notification_button)) }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_categories)) {
                    state.categories.forEach { category ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(category.name, style = MaterialTheme.typography.bodyMedium)
                            if (!category.isBuiltIn) {
                                TextButton(onClick = { viewModel.deleteCategory(category) }) { Text(stringResource(R.string.settings_remove_category)) }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_backup)) {
                    Text(
                        state.lastBackupTimestamp?.let { stringResource(R.string.settings_last_backup, it) } ?: stringResource(R.string.settings_no_backup_yet),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Button(onClick = { createBackupLauncher.launch("wishbell_backup.zip") }) { Text(stringResource(R.string.settings_backup_now)) }
                        OutlinedButton(onClick = { restoreBackupLauncher.launch(arrayOf("application/zip")) }) { Text(stringResource(R.string.settings_restore)) }
                    }
                    Text(
                        stringResource(R.string.settings_backup_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.settings_section_about)) {
                    TextButton(onClick = { showPrivacyPolicy = true }) { Text(stringResource(R.string.settings_privacy_policy)) }
                    Text(
                        stringResource(R.string.settings_version_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(initialHour = state.defaultReminderHour, initialMinute = state.defaultReminderMinute, is24Hour = false)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setDefaultReminderTime(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text(stringResource(R.string.common_cancel)) } },
            text = { TimePicker(state = timeState) }
        )
    }

    if (showPrivacyPolicy) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicy = false },
            confirmButton = { TextButton(onClick = { showPrivacyPolicy = false }) { Text(stringResource(R.string.common_close)) } },
            title = { Text(stringResource(R.string.settings_privacy_policy_title)) },
            text = {
                Text(
                    stringResource(R.string.settings_privacy_policy_body),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
            content()
        }
    }
}

@Composable
private fun SettingsRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onClick) { Text(value) }
    }
}

@Composable
private fun SettingsSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
