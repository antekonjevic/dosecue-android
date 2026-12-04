# Phase 6: Settings and Preferences

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Implement the Settings screen with medication management access, notification preference controls, data export/clear, timezone handling, and about section.

**Prerequisites:** Phase 0-5 complete (all screens, data layer, notification engine, medication list).

**Deliverables:**
- `SettingsScreen` with sectioned layout (Medications, Reminders, Data, About)
- `SettingsViewModel` reading/writing user preferences
- Notification tone picker integration (system ringtone picker)
- Adherence data export to JSON via share sheet
- History clear with confirmation dialog
- Timezone selection with alarm rescheduling
- Integration into bottom navigation (replacing Settings placeholder)

---

## 2. Dependencies and Build Changes

No new dependencies. All required libraries are configured from prior phases.

---

## 3. File Manifest

All source files under `app/app/src/main/java/com/ip/dosecue/`.

| File Path | Action | Purpose |
|---|---|---|
| `ui/settings/SettingsScreen.kt` | CREATE | Settings screen composable with all sections |
| `ui/settings/SettingsViewModel.kt` | CREATE | ViewModel for reading/writing preferences |
| `ui/settings/SettingsUiState.kt` | CREATE | UI state data class |
| `util/DataExporter.kt` | CREATE | Utility to export dose log data to JSON |
| `ui/navigation/DoseCueNavGraph.kt` | MODIFY | Replace Settings placeholder with actual screen |

---

## 4. Data Contracts

### 4.1 SettingsUiState

**File:** `ui/settings/SettingsUiState.kt`

```kotlin
package com.ip.dosecue.ui.settings

import com.ip.dosecue.data.preferences.UserPreferences

data class SettingsUiState(
    val isLoading: Boolean = true,
    val preferences: UserPreferences = UserPreferences(),
    val showClearHistoryDialog: Boolean = false,
    val isExporting: Boolean = false,
    val exportSuccess: Boolean = false,
    val clearSuccess: Boolean = false,
)
```

### 4.2 Export JSON Format

The exported JSON follows this structure:

```json
{
  "exportDate": "2026-02-13T10:30:00",
  "appVersion": "1.0",
  "doseLogs": [
    {
      "medicationId": 1,
      "scheduledDate": "2026-02-12",
      "scheduledTime": "08:00",
      "status": "TAKEN",
      "actionTimestamp": 1739356800000
    }
  ]
}
```

---

## 5. Architecture Diagram

```mermaid
flowchart TD
    subgraph data [Data Layer]
        PrefsRepo["UserPreferencesRepository"]
        LogRepo["DoseLogRepository"]
        Exporter["DataExporter"]
    end

    subgraph vm [SettingsViewModel]
        ReadPrefs["Read preferences Flow"]
        WritePrefs["Update individual prefs"]
        Export["Export dose logs"]
        ClearHistory["Delete all dose logs"]
        Reschedule["Reschedule alarms\non timezone change"]
    end

    subgraph ui [SettingsScreen]
        MedSection["Medications Section"]
        ReminderSection["Reminders Section"]
        DataSection["Data Section"]
        AboutSection["About Section"]
    end

    PrefsRepo --> ReadPrefs
    WritePrefs --> PrefsRepo
    LogRepo --> Export
    LogRepo --> ClearHistory
    Exporter --> Export
    ReadPrefs --> ui
    MedSection --> NavToMedList["Navigate to\nMedicationListScreen"]
    Reschedule --> AlarmScheduler["AlarmScheduler\n.scheduleAllActiveAlarms()"]
```

---

## 6. Detailed Component Specifications

### 6.1 SettingsViewModel

**File:** `ui/settings/SettingsViewModel.kt`

```kotlin
package com.ip.dosecue.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.data.preferences.UserPreferencesRepository
import com.ip.dosecue.data.repository.DoseLogRepository
import com.ip.dosecue.service.alarm.AlarmScheduler
import com.ip.dosecue.util.DataExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val doseLogRepository: DoseLogRepository,
    private val alarmScheduler: AlarmScheduler,
    private val dataExporter: DataExporter,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            userPreferencesRepository.userPreferences.collect { prefs ->
                _uiState.update {
                    it.copy(isLoading = false, preferences = prefs)
                }
            }
        }
    }

    fun onSoundToggled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateSoundEnabled(enabled)
        }
    }

    fun onVibrationToggled(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.updateVibrationEnabled(enabled)
        }
    }

    fun onSnoozeDurationChanged(minutes: Int) {
        viewModelScope.launch {
            userPreferencesRepository.updateSnoozeDuration(minutes)
        }
    }

    fun onDndWindowChanged(
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
    ) {
        viewModelScope.launch {
            userPreferencesRepository.updateDndWindow(startHour, startMinute, endHour, endMinute)
        }
    }

    fun onTimezoneChanged(timezoneId: String) {
        viewModelScope.launch {
            userPreferencesRepository.updateTimezone(timezoneId)
            // Reschedule all alarms with new timezone
            alarmScheduler.scheduleAllActiveAlarms()
        }
    }

    fun onNotificationToneChanged(uri: String?) {
        viewModelScope.launch {
            userPreferencesRepository.updateNotificationToneUri(uri)
        }
    }

    fun onShowClearHistoryDialog() {
        _uiState.update { it.copy(showClearHistoryDialog = true) }
    }

    fun onDismissClearHistoryDialog() {
        _uiState.update { it.copy(showClearHistoryDialog = false) }
    }

    fun onConfirmClearHistory() {
        viewModelScope.launch {
            doseLogRepository.deleteAll()
            _uiState.update {
                it.copy(showClearHistoryDialog = false, clearSuccess = true)
            }
        }
    }

    fun onExportData(): Intent? {
        var shareIntent: Intent? = null
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val logs = doseLogRepository.getByDateRange(
                    java.time.LocalDate.now().minusYears(1),
                    java.time.LocalDate.now(),
                ).first()
                val json = dataExporter.exportToJson(logs)

                val file = File(context.cacheDir, "dosecue_export.json")
                file.writeText(json)

                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )

                shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                _uiState.update { it.copy(isExporting = false, exportSuccess = true) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isExporting = false) }
            }
        }
        return shareIntent
    }

    fun resetExportSuccess() {
        _uiState.update { it.copy(exportSuccess = false) }
    }

    fun resetClearSuccess() {
        _uiState.update { it.copy(clearSuccess = false) }
    }
}
```

**Note on export:** The export uses `FileProvider` to share the JSON file via the system share sheet. This requires a `FileProvider` declaration in the manifest and a `file_paths.xml` resource.

### 6.2 FileProvider Setup

**File:** `app/app/src/main/res/xml/file_paths.xml` (CREATE)

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <cache-path name="exports" path="/" />
</paths>
```

**Manifest addition** inside `<application>`:

```xml
        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data
                android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/file_paths" />
        </provider>
```

### 6.3 DataExporter

**File:** `util/DataExporter.kt`

```kotlin
package com.ip.dosecue.util

import com.ip.dosecue.data.db.DoseLog
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import javax.inject.Inject

class DataExporter @Inject constructor() {

    fun exportToJson(doseLogs: List<DoseLog>): String {
        val root = JSONObject()
        root.put("exportDate", LocalDateTime.now().toString())
        root.put("appVersion", "1.0")

        val logsArray = JSONArray()
        doseLogs.forEach { log ->
            val logObj = JSONObject().apply {
                put("medicationId", log.medicationId)
                put("scheduledDate", log.scheduledDate.toString())
                put("scheduledTime", log.scheduledTime.toString())
                put("status", log.status.name)
                put("actionTimestamp", log.actionTimestamp ?: JSONObject.NULL)
            }
            logsArray.put(logObj)
        }
        root.put("doseLogs", logsArray)

        return root.toString(2) // Pretty-print with 2-space indentation
    }
}
```

Uses `org.json` which is part of the Android SDK (no external dependency needed).

### 6.4 SettingsScreen

**File:** `ui/settings/SettingsScreen.kt`

```kotlin
package com.ip.dosecue.ui.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateToMedicationList: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Ringtone picker launcher
    val ringtoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data
                ?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            viewModel.onNotificationToneChanged(uri?.toString())
        }
    }

    // DND time pickers
    var showDndStartPicker by remember { mutableStateOf(false) }
    var showDndEndPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") })
        },
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState()),
            ) {
                // --- MEDICATIONS SECTION ---
                SectionHeader("Medications")
                SettingsRow(
                    title = "Manage Medications",
                    subtitle = "Add, edit, or remove medications",
                    onClick = onNavigateToMedicationList,
                    trailing = {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open",
                        )
                    },
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                // --- REMINDERS SECTION ---
                SectionHeader("Reminders")

                // Sound toggle
                SettingsRow(
                    title = "Notification Sound",
                    trailing = {
                        Switch(
                            checked = uiState.preferences.soundEnabled,
                            onCheckedChange = { viewModel.onSoundToggled(it) },
                        )
                    },
                )

                // Tone picker
                if (uiState.preferences.soundEnabled) {
                    SettingsRow(
                        title = "Notification Tone",
                        subtitle = "Select ringtone",
                        onClick = {
                            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_TYPE,
                                    RingtoneManager.TYPE_NOTIFICATION
                                )
                                putExtra(
                                    RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT,
                                    true
                                )
                                uiState.preferences.notificationToneUri?.let { uriStr ->
                                    putExtra(
                                        RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,
                                        Uri.parse(uriStr)
                                    )
                                }
                            }
                            ringtoneLauncher.launch(intent)
                        },
                    )
                }

                // Vibration toggle
                SettingsRow(
                    title = "Vibration",
                    trailing = {
                        Switch(
                            checked = uiState.preferences.vibrationEnabled,
                            onCheckedChange = { viewModel.onVibrationToggled(it) },
                        )
                    },
                )

                // Snooze duration
                SettingsRow(title = "Snooze Duration")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    listOf(15, 30, 60).forEach { minutes ->
                        FilterChip(
                            selected = uiState.preferences.snoozeDurationMinutes == minutes,
                            onClick = { viewModel.onSnoozeDurationChanged(minutes) },
                            label = { Text("${minutes}min") },
                        )
                    }
                }

                // DND window
                val dndStartText = String.format(
                    "%02d:%02d",
                    uiState.preferences.dndStartHour,
                    uiState.preferences.dndStartMinute,
                )
                val dndEndText = String.format(
                    "%02d:%02d",
                    uiState.preferences.dndEndHour,
                    uiState.preferences.dndEndMinute,
                )
                SettingsRow(
                    title = "Do Not Disturb",
                    subtitle = "$dndStartText - $dndEndText",
                    onClick = { showDndStartPicker = true },
                )

                // Timezone
                SettingsRow(
                    title = "Timezone",
                    subtitle = uiState.preferences.timezoneId,
                    onClick = {
                        // Open system date/time settings
                        context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS))
                    },
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                // --- DATA SECTION ---
                SectionHeader("Data")

                SettingsRow(
                    title = "Export Adherence History",
                    subtitle = "Share as JSON file",
                    onClick = {
                        val intent = viewModel.onExportData()
                        if (intent != null) {
                            context.startActivity(Intent.createChooser(intent, "Export Data"))
                        }
                    },
                )

                SettingsRow(
                    title = "Clear History",
                    subtitle = "Delete all dose log data",
                    onClick = { viewModel.onShowClearHistoryDialog() },
                    titleColor = MaterialTheme.colorScheme.error,
                )

                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                // --- ABOUT SECTION ---
                SectionHeader("About")

                SettingsRow(
                    title = "Version",
                    subtitle = "1.0",
                )

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // Clear history confirmation dialog
    if (uiState.showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onDismissClearHistoryDialog() },
            title = { Text("Clear History") },
            text = { Text("This will permanently delete all dose log data. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.onConfirmClearHistory() },
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onDismissClearHistoryDialog() }) {
                    Text("Cancel")
                }
            },
        )
    }

    // DND Start Time Picker
    if (showDndStartPicker) {
        val state = rememberTimePickerState(
            initialHour = uiState.preferences.dndStartHour,
            initialMinute = uiState.preferences.dndStartMinute,
        )
        AlertDialog(
            onDismissRequest = { showDndStartPicker = false },
            title = { Text("DND Start Time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDndStartPicker = false
                        showDndEndPicker = true
                        viewModel.onDndWindowChanged(
                            startHour = state.hour,
                            startMinute = state.minute,
                            endHour = uiState.preferences.dndEndHour,
                            endMinute = uiState.preferences.dndEndMinute,
                        )
                    },
                ) {
                    Text("Next: End Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDndStartPicker = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    // DND End Time Picker
    if (showDndEndPicker) {
        val state = rememberTimePickerState(
            initialHour = uiState.preferences.dndEndHour,
            initialMinute = uiState.preferences.dndEndMinute,
        )
        AlertDialog(
            onDismissRequest = { showDndEndPicker = false },
            title = { Text("DND End Time") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDndEndPicker = false
                        viewModel.onDndWindowChanged(
                            startHour = uiState.preferences.dndStartHour,
                            startMinute = uiState.preferences.dndStartMinute,
                            endHour = state.hour,
                            endMinute = state.minute,
                        )
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDndEndPicker = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    titleColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = titleColor,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}
```

---

## 7. Navigation Changes

Replace the Settings placeholder in `DoseCueNavGraph`:

```kotlin
composable(Routes.SETTINGS) {
    SettingsScreen(
        onNavigateToMedicationList = {
            navController.navigate(Routes.MEDICATION_LIST)
        },
    )
}
```

---

## 8. Error Handling and Edge Cases

| Scenario | Handling |
|---|---|
| Export with no logs | Exports a JSON file with empty `doseLogs` array. Still valid JSON. |
| Export fails (disk full, etc.) | Caught by try-catch in ViewModel. `isExporting` set back to false. |
| Clear history with no logs | `deleteAll()` is a no-op. Success message still shown. |
| Ringtone picker cancelled | `RESULT_CANCELED` is handled by the launcher; no change to tone setting. |
| Timezone changed | `scheduleAllActiveAlarms()` reschedules all alarms. In-flight notifications are not affected (they are based on epoch millis). |
| FileProvider not declared | App crashes when trying to share. Ensure `<provider>` is in manifest. |

---

## 9. Verification Criteria

1. **Build:** `./gradlew assembleDebug` succeeds
2. **Settings tab:** Tapping Settings in bottom nav shows the settings screen
3. **Medications section:** Tapping "Manage Medications" navigates to MedicationListScreen
4. **Sound toggle:** Toggling sound updates the preference immediately
5. **Ringtone picker:** Tapping "Notification Tone" opens system ringtone picker
6. **Vibration toggle:** Works correctly
7. **Snooze chips:** Selecting 15/30/60 min updates preference
8. **DND pickers:** Start and end time pickers work; values persist after app restart
9. **Export:** Tapping "Export" generates JSON and opens share sheet
10. **Clear history:** Confirmation dialog appears; confirming clears all dose logs
11. **About section:** Shows version "1.0"

---

## 10. Dependency on Other Phases

**Contracts this phase establishes that later phases consume:**

| Contract | Consumed By |
|---|---|
| `SettingsScreen` composable | Phase 7 (accessibility audit) |
| FileProvider config | None (self-contained) |
| `DataExporter` | Phase 8 (unit tests) |

**Do not change after this phase without updating dependents:**
- `SettingsScreen` callback signature (`onNavigateToMedicationList`)
- FileProvider authority pattern (`${applicationId}.fileprovider`)
