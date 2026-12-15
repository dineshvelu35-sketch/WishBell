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
import androidx.compose.ui.unit.dp
import com.wishbell.app.data.model.AppLanguage
import com.wishbell.app.data.model.ThemeMode
import com.wishbell.app.notifications.NotificationHelper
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
                    snackbarHostState.showSnackbar(if (success) "Backup saved." else "Backup failed: ${error ?: "unknown error"}")
                }
            }
        }
    }
    val restoreBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.restoreBackup(uri) { success, error ->
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(if (success) "Backup restored." else "Restore failed: ${error ?: "unknown error"}")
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
            item { Text("Settings", style = MaterialTheme.typography.headlineMedium) }

            item {
                SettingsSection(title = "Appearance") {
                    Text("Theme", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)
                            ) { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        }
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 4.dp))
                    Text("Language", style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        AppLanguage.entries.forEachIndexed { index, lang ->
                            SegmentedButton(
                                selected = state.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(index, AppLanguage.entries.size)
                            ) { Text(if (lang == AppLanguage.ENGLISH) "English" else "தமிழ்") }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = "Reminders & Notifications") {
                    if (!state.exactAlarmsAllowed) {
                        Text(
                            "Exact alarms aren't allowed for WishBell, so reminders may arrive a little late. Tap to fix in system settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    SettingsRow("Default reminder time", "%02d:%02d".format(state.defaultReminderHour, state.defaultReminderMinute)) {
                        showTimePicker = true
                    }
                    SettingsSwitchRow("Show photos in notifications", state.showPhotosInNotifications, viewModel::setShowPhotosInNotifications)
                    SettingsSwitchRow("Show photos on lock screen", state.showPhotosOnLockScreen, viewModel::setShowPhotosOnLockScreen)
                    SettingsSwitchRow("Show photo on home-screen widget", state.widgetShowPhoto, viewModel::setWidgetShowPhoto)
                    OutlinedButton(
                        onClick = { NotificationHelper.showTestNotification(context) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) { Text("Send a test notification") }
                }
            }

            item {
                SettingsSection(title = "Categories") {
                    state.categories.forEach { category ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(category.name, style = MaterialTheme.typography.bodyMedium)
                            if (!category.isBuiltIn) {
                                TextButton(onClick = { viewModel.deleteCategory(category) }) { Text("Remove") }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection(title = "Backup & Restore") {
                    Text(
                        state.lastBackupTimestamp?.let { "Last backup: $it" } ?: "No backup yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Button(onClick = { createBackupLauncher.launch("wishbell_backup.zip") }) { Text("Back up now") }
                        OutlinedButton(onClick = { restoreBackupLauncher.launch(arrayOf("application/zip")) }) { Text("Restore") }
                    }
                    Text(
                        "Everything stays on this device — backups are a single file you choose where to save.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            item {
                SettingsSection(title = "About") {
                    TextButton(onClick = { showPrivacyPolicy = true }) { Text("Privacy policy") }
                    Text(
                        "WishBell v1.0.0 — fully offline, no ads, no account required.",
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
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancel") } },
            text = { TimePicker(state = timeState) }
        )
    }

    if (showPrivacyPolicy) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicy = false },
            confirmButton = { TextButton(onClick = { showPrivacyPolicy = false }) { Text("Close") } },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "WishBell stores everything you enter — names, dates, notes, photos, and backups — only on this device. " +
                        "The app has no internet permission, makes no network requests, shows no ads, and contains no analytics or tracking. " +
                        "Photos you add are compressed and saved to the app's private storage, never uploaded anywhere. " +
                        "A backup is a single .zip file you create and restore yourself; WishBell never sends it anywhere on its own. " +
                        "Uninstalling the app removes all of its data unless you've saved a backup file yourself.",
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
