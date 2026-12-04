package com.ip.dosecue.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ip.dosecue.core.common.NotificationChannels
import com.ip.dosecue.core.designsystem.rememberTimeFormatter
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.model.UserPreferences
import com.ip.dosecue.core.ui.ExactAlarmBanner
import java.time.LocalTime

@Composable
fun SettingsScreen(onNavigateToMedicationList: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.settings_export_chooser)

    // Each finished export is handed to the share sheet exactly once.
    LaunchedEffect(viewModel) {
        viewModel.exportReady.collect { uri -> context.shareExport(uri, chooserTitle) }
    }

    SettingsContent(
        uiState = uiState,
        onNavigateToMedicationList = onNavigateToMedicationList,
        onOpenSoundSettings = { context.openReminderChannelSettings() },
        onOpenTimeSettings = { context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS)) },
        onSnoozeDurationChange = viewModel::onSnoozeDurationChanged,
        onQuietHoursChange = viewModel::onQuietHoursChanged,
        onExport = viewModel::onExportData,
        onClearHistory = viewModel::onShowClearHistoryDialog,
        onConfirmClearHistory = viewModel::onConfirmClearHistory,
        onDismissClearHistory = viewModel::onDismissClearHistoryDialog,
        onMessageDismiss = viewModel::onMessageShown,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsContent(
    uiState: SettingsUiState,
    onNavigateToMedicationList: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenTimeSettings: () -> Unit,
    onSnoozeDurationChange: (Int) -> Unit,
    onQuietHoursChange: (LocalTime, LocalTime) -> Unit,
    onExport: () -> Unit,
    onClearHistory: () -> Unit,
    onConfirmClearHistory: () -> Unit,
    onDismissClearHistory: () -> Unit,
    onMessageDismiss: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = uiState.message?.let {
        stringResource(
            when (it) {
                SettingsMessage.HISTORY_CLEARED -> R.string.settings_history_cleared
                SettingsMessage.EXPORT_FAILED -> R.string.settings_export_failed
            },
        )
    }
    val currentOnMessageDismiss by rememberUpdatedState(onMessageDismiss)
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            currentOnMessageDismiss()
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            ExactAlarmBanner(modifier = Modifier.padding(16.dp))

            SectionHeader(R.string.settings_section_medications)
            SettingsRow(
                title = stringResource(R.string.settings_manage_medications),
                subtitle = stringResource(R.string.settings_manage_medications_summary),
                onClick = onNavigateToMedicationList,
                trailing = { Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null) },
            )

            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SectionHeader(R.string.settings_section_reminders)
            SettingsRow(
                title = stringResource(R.string.settings_sound_vibration),
                subtitle = stringResource(R.string.settings_sound_vibration_summary),
                onClick = onOpenSoundSettings,
            )
            SnoozeSelector(uiState.preferences.snoozeDurationMinutes, onSnoozeDurationChange)
            QuietHoursRow(uiState.preferences, onQuietHoursChange)
            SettingsRow(
                title = stringResource(R.string.settings_timezone),
                subtitle = uiState.timezoneId,
                onClick = onOpenTimeSettings,
            )

            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SectionHeader(R.string.settings_section_data)
            SettingsRow(
                title = stringResource(R.string.settings_export),
                subtitle = stringResource(if (uiState.isExporting) R.string.settings_exporting else R.string.settings_export_summary),
                onClick = onExport.takeUnless { uiState.isExporting },
            )
            SettingsRow(
                title = stringResource(R.string.settings_clear_history),
                subtitle = stringResource(R.string.settings_clear_history_summary),
                onClick = onClearHistory,
                titleColor = MaterialTheme.colorScheme.error,
            )

            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            SectionHeader(R.string.settings_section_about)
            SettingsRow(title = stringResource(R.string.settings_version), subtitle = uiState.appVersion)
            Spacer(Modifier.height(32.dp))
        }
    }

    if (uiState.showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = onDismissClearHistory,
            title = { Text(stringResource(R.string.settings_clear_history)) },
            text = { Text(stringResource(R.string.settings_clear_history_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmClearHistory) {
                    Text(stringResource(R.string.settings_clear), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = onDismissClearHistory) { Text(stringResource(R.string.settings_cancel)) } },
        )
    }
}

@Composable
private fun SnoozeSelector(selectedMinutes: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    // One root, so callers lay this out as a single unit.
    Column(modifier) {
        SettingsRow(title = stringResource(R.string.settings_snooze))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SNOOZE_OPTIONS_MINUTES.forEach { minutes ->
                FilterChip(
                    selected = selectedMinutes == minutes,
                    onClick = { onChange(minutes) },
                    label = { Text(pluralStringResource(R.plurals.settings_snooze_minutes, minutes, minutes)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

/** Two-step picker (start, then end). Nothing is saved until the end time is confirmed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuietHoursRow(preferences: UserPreferences, onChange: (LocalTime, LocalTime) -> Unit) {
    val start = LocalTime.of(preferences.dndStartHour, preferences.dndStartMinute)
    val end = LocalTime.of(preferences.dndEndHour, preferences.dndEndMinute)
    val formatter = rememberTimeFormatter()

    var step by rememberSaveable { mutableStateOf(QuietHoursStep.CLOSED) }
    var pendingStart by rememberSaveable { mutableStateOf(start) }

    SettingsRow(
        title = stringResource(R.string.settings_quiet_hours),
        subtitle = stringResource(R.string.settings_quiet_hours_summary, start.format(formatter), end.format(formatter)),
        onClick = {
            pendingStart = start
            step = QuietHoursStep.START
        },
    )

    when (step) {
        QuietHoursStep.CLOSED -> Unit

        QuietHoursStep.START -> TimePickerDialog(
            title = stringResource(R.string.settings_quiet_hours_start),
            initial = start,
            confirmLabel = stringResource(R.string.settings_next),
            onConfirm = {
                pendingStart = it
                step = QuietHoursStep.END
            },
            onDismiss = { step = QuietHoursStep.CLOSED },
        )

        QuietHoursStep.END -> TimePickerDialog(
            title = stringResource(R.string.settings_quiet_hours_end),
            initial = end,
            confirmLabel = stringResource(R.string.settings_save),
            onConfirm = {
                onChange(pendingStart, it)
                step = QuietHoursStep.CLOSED
            },
            onDismiss = { step = QuietHoursStep.CLOSED },
        )
    }
}

private enum class QuietHoursStep { CLOSED, START, END }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    title: String,
    initial: LocalTime,
    confirmLabel: String,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = state) },
        confirmButton = { TextButton(onClick = { onConfirm(LocalTime.of(state.hour, state.minute)) }) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) } },
    )
}

@Composable
private fun SectionHeader(titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { heading() },
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing?.invoke()
    }
}

/** Since Android 8 the reminder channel owns sound and vibration; send the user straight there. */
private fun Context.openReminderChannelSettings() {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, NotificationChannels.REMINDERS)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
    }
    startActivity(intent)
}

private fun Context.shareExport(uri: Uri, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/json")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(send, chooserTitle))
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun SettingsContentPreview() {
    DoseCueTheme {
        SettingsContent(
            uiState = SettingsUiState(isLoading = false, timezoneId = "Europe/Zagreb", appVersion = "1.0"),
            onNavigateToMedicationList = {},
            onOpenSoundSettings = {},
            onOpenTimeSettings = {},
            onSnoozeDurationChange = {},
            onQuietHoursChange = { _, _ -> },
            onExport = {},
            onClearHistory = {},
            onConfirmClearHistory = {},
            onDismissClearHistory = {},
            onMessageDismiss = {},
        )
    }
}
