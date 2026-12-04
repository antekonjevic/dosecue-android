# Phase 4: Home Dashboard

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Implement the main dashboard screen (the "what do I need to do now?" view) and the focused MedicationAction screen that opens from notification deep links, completing the core daily user loop.

**Prerequisites:** Phase 0 (navigation, theme), Phase 1 (entities, repositories), Phase 2 (medication CRUD), Phase 3 (notifications, `DoseScheduleCalculator`, alarm scheduling, deep links).

**Deliverables:**
- `DashboardScreen` with sectioned layout (Due Soon, Completed, Later Today) and daily progress bar
- `DashboardViewModel` combining medications and dose logs for today
- `MedicationActionScreen` (the focused single-dose confirmation screen opened from notifications)
- `MedicationActionViewModel` handling taken/skip/snooze actions
- Bottom navigation bar for Dashboard / History / Settings
- Updated `DoseCueNavGraph` replacing remaining placeholders

---

## 2. Dependencies and Build Changes

No new dependencies. All required libraries are configured from prior phases.

---

## 3. File Manifest

All source files under `app/app/src/main/java/com/ip/dosecue/`.

| File Path | Action | Purpose |
|---|---|---|
| `ui/dashboard/DashboardScreen.kt` | CREATE | Main dashboard composable with sections |
| `ui/dashboard/DashboardViewModel.kt` | CREATE | ViewModel combining meds + logs into sectioned UI state |
| `ui/dashboard/DashboardUiState.kt` | CREATE | UI state data classes for dashboard |
| `ui/action/MedicationActionScreen.kt` | CREATE | Focused dose-confirmation screen |
| `ui/action/MedicationActionViewModel.kt` | CREATE | ViewModel for dose action handling |
| `ui/action/MedicationActionUiState.kt` | CREATE | UI state for action screen |
| `ui/components/BottomNavBar.kt` | CREATE | Shared bottom navigation bar composable |
| `ui/components/DoseProgressBar.kt` | CREATE | Daily progress bar composable |
| `ui/navigation/DoseCueNavGraph.kt` | MODIFY | Replace Dashboard and MedicationAction placeholders, add bottom nav scaffold |

---

## 4. Data Contracts

### 4.1 DashboardUiState

**File:** `ui/dashboard/DashboardUiState.kt`

```kotlin
package com.ip.dosecue.ui.dashboard

import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.db.Medication
import com.ip.dosecue.data.model.DoseStatus
import java.time.LocalTime

data class DashboardUiState(
    val isLoading: Boolean = true,
    val dueSoon: List<DashboardDoseItem> = emptyList(),
    val completed: List<DashboardDoseItem> = emptyList(),
    val laterToday: List<DashboardDoseItem> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
)

data class DashboardDoseItem(
    val medication: Medication,
    val scheduledTime: LocalTime,
    val doseLog: DoseLog?,
    val status: DoseStatus,
)
```

**Section assignment logic:**
- **Due Soon:** Doses where `scheduledTime` is within the past 30 minutes or the next 2 hours, and status is PENDING or SNOOZED.
- **Completed:** Doses where status is TAKEN or SKIPPED.
- **Later Today:** Doses where `scheduledTime` is more than 2 hours in the future and status is PENDING.
- Items with status MISSED appear in the Completed section (they are resolved).

### 4.2 MedicationActionUiState

**File:** `ui/action/MedicationActionUiState.kt`

```kotlin
package com.ip.dosecue.ui.action

import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.db.Medication
import java.time.LocalTime

data class MedicationActionUiState(
    val isLoading: Boolean = true,
    val medication: Medication? = null,
    val scheduledTime: LocalTime? = null,
    val doseLog: DoseLog? = null,
    val todayCompletedCount: Int = 0,
    val todayTotalCount: Int = 0,
    val actionCompleted: Boolean = false,
)
```

---

## 5. Architecture and Flow Diagrams

### 5.1 Dashboard Data Flow

```mermaid
flowchart TD
    subgraph data [Data Layer]
        MedRepo["MedicationRepository\n.getAllActive()"]
        LogRepo["DoseLogRepository\n.getByDate(today)"]
        Calculator["DoseScheduleCalculator\n.getDoseTimesForDate()"]
    end

    subgraph vm [DashboardViewModel]
        Combine["combine(medications, doseLogs)"]
        Categorize["Categorize into sections:\nDue Soon / Completed / Later"]
        State["DashboardUiState"]
    end

    subgraph ui [DashboardScreen]
        Progress[DoseProgressBar]
        DueSoon[Due Soon Section]
        Completed[Completed Section]
        Later[Later Today Section]
    end

    MedRepo --> Combine
    LogRepo --> Combine
    Calculator --> Combine
    Combine --> Categorize
    Categorize --> State
    State --> Progress
    State --> DueSoon
    State --> Completed
    State --> Later
```

### 5.2 MedicationAction Flow

```mermaid
sequenceDiagram
    participant Notification
    participant NavGraph
    participant VM as MedicationActionVM
    participant Repo as DoseLogRepository
    participant Scheduler as AlarmScheduler

    Notification->>NavGraph: Deep link: dosecue://dose/{id}/{epoch}
    NavGraph->>VM: Create with medicationId + scheduledTimeEpoch
    VM->>Repo: Load medication + dose log
    VM-->>NavGraph: MedicationActionUiState
    NavGraph->>NavGraph: Render MedicationActionScreen

    Note over NavGraph: User taps "TAKEN"
    NavGraph->>VM: onTaken()
    VM->>Repo: updateStatus(TAKEN)
    VM->>Scheduler: cancelEscalations()
    VM-->>NavGraph: actionCompleted = true
    NavGraph->>NavGraph: Navigate back to Dashboard
```

---

## 6. Detailed Component Specifications

### 6.1 DashboardViewModel

**File:** `ui/dashboard/DashboardViewModel.kt`

```kotlin
package com.ip.dosecue.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.db.Medication
import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.data.repository.DoseLogRepository
import com.ip.dosecue.data.repository.MedicationRepository
import com.ip.dosecue.service.alarm.AlarmScheduler
import com.ip.dosecue.util.DoseScheduleCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository,
    private val alarmScheduler: AlarmScheduler,
) : ViewModel() {

    private val today = LocalDate.now()

    val uiState: StateFlow<DashboardUiState> = combine(
        medicationRepository.getAllActive(),
        doseLogRepository.getByDate(today),
    ) { medications, doseLogs ->
        buildDashboardState(medications, doseLogs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(),
    )

    fun markAsTaken(item: DashboardDoseItem) {
        viewModelScope.launch {
            val log = item.doseLog ?: createPendingLog(item)
            doseLogRepository.updateStatus(log.id, DoseStatus.TAKEN, System.currentTimeMillis())
            alarmScheduler.cancelEscalations(
                item.medication.id,
                item.scheduledTime.atDate(today)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
            )
        }
    }

    private suspend fun createPendingLog(item: DashboardDoseItem): DoseLog {
        val id = doseLogRepository.insert(
            DoseLog(
                medicationId = item.medication.id,
                scheduledDate = today,
                scheduledTime = item.scheduledTime,
                status = DoseStatus.PENDING,
                actionTimestamp = null,
            )
        )
        return doseLogRepository.getById(id)!!
    }

    private fun buildDashboardState(
        medications: List<Medication>,
        doseLogs: List<DoseLog>,
    ): DashboardUiState {
        val now = LocalTime.now()
        val dueSoonThreshold = now.plusHours(2)
        val dueSoonPastThreshold = now.minusMinutes(30)

        val allItems = mutableListOf<DashboardDoseItem>()

        for (medication in medications) {
            val times = DoseScheduleCalculator.getDoseTimesForDate(medication, today)
            for (time in times) {
                val matchingLog = doseLogs.find {
                    it.medicationId == medication.id &&
                        it.scheduledTime == time
                }
                val status = matchingLog?.status ?: DoseStatus.PENDING
                allItems.add(
                    DashboardDoseItem(
                        medication = medication,
                        scheduledTime = time,
                        doseLog = matchingLog,
                        status = status,
                    )
                )
            }
        }

        val dueSoon = allItems.filter { item ->
            (item.status == DoseStatus.PENDING || item.status == DoseStatus.SNOOZED) &&
                !item.scheduledTime.isBefore(dueSoonPastThreshold) &&
                item.scheduledTime.isBefore(dueSoonThreshold)
        }.sortedBy { it.scheduledTime }

        val completed = allItems.filter { item ->
            item.status == DoseStatus.TAKEN ||
                item.status == DoseStatus.SKIPPED ||
                item.status == DoseStatus.MISSED
        }.sortedBy { it.scheduledTime }

        val laterToday = allItems.filter { item ->
            item.status == DoseStatus.PENDING &&
                !item.scheduledTime.isBefore(dueSoonThreshold)
        }.sortedBy { it.scheduledTime }

        // Items that are overdue (past the 30-min window and still PENDING) go to dueSoon
        val overdue = allItems.filter { item ->
            (item.status == DoseStatus.PENDING || item.status == DoseStatus.SNOOZED) &&
                item.scheduledTime.isBefore(dueSoonPastThreshold)
        }.sortedBy { it.scheduledTime }

        val totalDueSoon = overdue + dueSoon

        val completedCount = completed.size
        val totalCount = allItems.size

        return DashboardUiState(
            isLoading = false,
            dueSoon = totalDueSoon,
            completed = completed,
            laterToday = laterToday,
            completedCount = completedCount,
            totalCount = totalCount,
        )
    }
}
```

**Key logic:**
- Uses `combine` on two Flows (medications + today's logs) to reactively rebuild state whenever either changes.
- `DoseScheduleCalculator.getDoseTimesForDate` determines which times apply today based on frequency.
- Matching logs to scheduled times: finds a DoseLog where `medicationId` and `scheduledTime` match.
- Overdue items (past the 30-min window, still PENDING) are shown in Due Soon at the top.
- `markAsTaken` creates a PENDING log if none exists (handles case where alarm hasn't fired yet), then updates to TAKEN.

### 6.2 DashboardScreen

**File:** `ui/dashboard/DashboardScreen.kt`

```kotlin
package com.ip.dosecue.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.ui.components.DoseProgressBar
import com.ip.dosecue.ui.theme.StatusTaken

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Today") },
            )
        },
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else if (uiState.totalCount == 0) {
            // Empty state
            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No medications scheduled.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onNavigateToSettings) {
                        Text("Add one in Settings")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Progress bar
                item {
                    DoseProgressBar(
                        completed = uiState.completedCount,
                        total = uiState.totalCount,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Due Soon section
                if (uiState.dueSoon.isNotEmpty()) {
                    item {
                        Text(
                            text = "DUE SOON",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(uiState.dueSoon, key = { "${it.medication.id}_${it.scheduledTime}" }) { item ->
                        DueSoonCard(
                            item = item,
                            onMarkAsTaken = { viewModel.markAsTaken(item) },
                        )
                    }
                }

                // Completed section
                if (uiState.completed.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "COMPLETED TODAY",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(uiState.completed, key = { "${it.medication.id}_${it.scheduledTime}_done" }) { item ->
                        CompletedCard(item = item)
                    }
                }

                // Later Today section
                if (uiState.laterToday.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "LATER TODAY",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(uiState.laterToday, key = { "${it.medication.id}_${it.scheduledTime}_later" }) { item ->
                        LaterTodayCard(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun DueSoonCard(
    item: DashboardDoseItem,
    onMarkAsTaken: () -> Unit,
) {
    val formatter = remember { java.time.format.DateTimeFormatter.ofPattern("h:mm a") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = item.medication.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${item.medication.dosage} at ${item.scheduledTime.format(formatter)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (item.medication.notes.isNotBlank()) {
                Text(
                    text = item.medication.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onMarkAsTaken,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text("Mark as Taken", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CompletedCard(item: DashboardDoseItem) {
    val formatter = remember { java.time.format.DateTimeFormatter.ofPattern("h:mm a") }
    val statusLabel = when (item.status) {
        DoseStatus.TAKEN -> "Taken"
        DoseStatus.SKIPPED -> "Skipped"
        DoseStatus.MISSED -> "Missed"
        else -> ""
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.medication.name,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = "${item.medication.dosage} at ${item.scheduledTime.format(formatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (item.status == DoseStatus.TAKEN) StatusTaken
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LaterTodayCard(item: DashboardDoseItem) {
    val formatter = remember { java.time.format.DateTimeFormatter.ofPattern("h:mm a") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = item.medication.name,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = "${item.medication.dosage} at ${item.scheduledTime.format(formatter)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
```

### 6.3 DoseProgressBar

**File:** `ui/components/DoseProgressBar.kt`

```kotlin
package com.ip.dosecue.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ip.dosecue.ui.theme.StatusTaken

@Composable
fun DoseProgressBar(
    completed: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val fraction = if (total > 0) completed.toFloat() / total else 0f

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "$completed of $total medications",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(6.dp))
                    .background(StatusTaken)
                    .animateContentSize(),
            )
        }
    }
}
```

### 6.4 MedicationActionViewModel

**File:** `ui/action/MedicationActionViewModel.kt`

```kotlin
package com.ip.dosecue.ui.action

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.data.preferences.UserPreferencesRepository
import com.ip.dosecue.data.repository.DoseLogRepository
import com.ip.dosecue.data.repository.MedicationRepository
import com.ip.dosecue.service.alarm.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class MedicationActionViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository,
    private val alarmScheduler: AlarmScheduler,
    private val userPreferencesRepository: UserPreferencesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val medicationId: Long = savedStateHandle.get<Long>("medicationId") ?: 0L
    private val scheduledTimeEpoch: Long = savedStateHandle.get<Long>("scheduledTimeEpoch") ?: 0L

    private val _uiState = MutableStateFlow(MedicationActionUiState())
    val uiState: StateFlow<MedicationActionUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val medication = medicationRepository.getById(medicationId)
            if (medication == null) {
                _uiState.update { it.copy(isLoading = false) }
                return@launch
            }

            val scheduledZdt = Instant.ofEpochMilli(scheduledTimeEpoch)
                .atZone(ZoneId.systemDefault())
            val scheduledDate = scheduledZdt.toLocalDate()
            val scheduledTime = scheduledZdt.toLocalTime()

            var doseLog = doseLogRepository.getByMedicationDateAndTime(
                medicationId, scheduledDate, scheduledTime.toString()
            )

            // Create PENDING log if it doesn't exist
            if (doseLog == null) {
                val id = doseLogRepository.insert(
                    DoseLog(
                        medicationId = medicationId,
                        scheduledDate = scheduledDate,
                        scheduledTime = scheduledTime,
                        status = DoseStatus.PENDING,
                        actionTimestamp = null,
                    )
                )
                doseLog = doseLogRepository.getById(id)
            }

            // Count today's progress
            val todayLogs = doseLogRepository.getByMedicationAndDate(medicationId, LocalDate.now())
            // Also count from all medications for overall progress
            val allTodayLogs = doseLogRepository.getByDate(LocalDate.now()).first()
            val completedCount = allTodayLogs.count {
                it.status == DoseStatus.TAKEN || it.status == DoseStatus.SKIPPED || it.status == DoseStatus.MISSED
            }
            val totalCount = allTodayLogs.size

            _uiState.update {
                it.copy(
                    isLoading = false,
                    medication = medication,
                    scheduledTime = scheduledTime,
                    doseLog = doseLog,
                    todayCompletedCount = completedCount,
                    todayTotalCount = totalCount,
                )
            }
        }
    }

    fun onTaken() {
        updateDoseStatus(DoseStatus.TAKEN)
    }

    fun onSkipped() {
        updateDoseStatus(DoseStatus.SKIPPED)
    }

    fun onSnoozed() {
        viewModelScope.launch {
            val log = _uiState.value.doseLog ?: return@launch
            doseLogRepository.updateStatus(log.id, DoseStatus.SNOOZED, System.currentTimeMillis())

            val preferences = userPreferencesRepository.userPreferences.first()
            val medication = _uiState.value.medication ?: return@launch
            alarmScheduler.scheduleSnooze(
                medicationId = medication.id,
                medicationName = medication.name,
                dosage = medication.dosage,
                scheduledTimeEpoch = scheduledTimeEpoch,
                snoozeDurationMinutes = preferences.snoozeDurationMinutes,
            )

            _uiState.update { it.copy(actionCompleted = true) }
        }
    }

    private fun updateDoseStatus(status: DoseStatus) {
        viewModelScope.launch {
            val log = _uiState.value.doseLog ?: return@launch
            doseLogRepository.updateStatus(log.id, status, System.currentTimeMillis())
            alarmScheduler.cancelEscalations(medicationId, scheduledTimeEpoch)
            _uiState.update { it.copy(actionCompleted = true) }
        }
    }
}
```

### 6.5 MedicationActionScreen

**File:** `ui/action/MedicationActionScreen.kt`

```kotlin
package com.ip.dosecue.ui.action

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ip.dosecue.ui.theme.StatusTaken

@Composable
fun MedicationActionScreen(
    onNavigateBack: () -> Unit,
    viewModel: MedicationActionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.actionCompleted) {
        if (uiState.actionCompleted) {
            onNavigateBack()
        }
    }

    if (uiState.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val medication = uiState.medication ?: run {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Medication not found")
        }
        return
    }

    val formatter = remember { java.time.format.DateTimeFormatter.ofPattern("h:mm a") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Time
        Text(
            text = uiState.scheduledTime?.format(formatter) ?: "",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Medication info
        Text(
            text = medication.name,
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = medication.dosage,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (medication.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = medication.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(48.dp))

        // TAKEN button (primary, large)
        Button(
            onClick = { viewModel.onTaken() },
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = StatusTaken,
            ),
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("TAKEN", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(modifier = Modifier.height(16.dp))

        // SKIP button (secondary, less prominent)
        OutlinedButton(
            onClick = { viewModel.onSkipped() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Skip", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // SNOOZE button (tertiary)
        TextButton(
            onClick = { viewModel.onSnoozed() },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text("Snooze", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Today's progress
        if (uiState.todayTotalCount > 0) {
            Text(
                text = "${uiState.todayCompletedCount} of ${uiState.todayTotalCount} today",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
```

**Key UI principles:**
- TAKEN button is largest (64dp), green, with check icon -- impossible to miss
- Skip is secondary (outlined), accessible but not highlighted
- Snooze is tertiary (text button), separate from the other two
- Today's progress is shown at the bottom for context
- `actionCompleted` triggers navigation back via `LaunchedEffect`

### 6.6 BottomNavBar

**File:** `ui/components/BottomNavBar.kt`

```kotlin
package com.ip.dosecue.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.ip.dosecue.ui.navigation.Routes

data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String,
)

val bottomNavItems = listOf(
    BottomNavItem("Home", Icons.Default.Home, Routes.DASHBOARD),
    BottomNavItem("History", Icons.Default.DateRange, Routes.HISTORY),
    BottomNavItem("Settings", Icons.Default.Settings, Routes.SETTINGS),
)

@Composable
fun BottomNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    NavigationBar {
        bottomNavItems.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = { onNavigate(item.route) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
            )
        }
    }
}
```

---

## 7. Navigation Changes

### 7.1 Updated DoseCueNavGraph

The nav graph must be restructured to include a `Scaffold` with `BottomNavBar` for the three main screens (Dashboard, History, Settings), while keeping MedicationAction and other screens as full-screen overlays without the bottom bar.

```kotlin
@Composable
fun DoseCueNavGraph() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val onboardingHelper: OnboardingHelperViewModel = hiltViewModel()
    val userPreferences by onboardingHelper.userPreferencesRepository
        .userPreferences.collectAsStateWithLifecycle(
            initialValue = UserPreferences()
        )

    val startDestination = if (userPreferences.onboardingComplete) {
        Routes.DASHBOARD
    } else {
        Routes.ONBOARDING
    }

    // Show bottom nav only on main screens
    val showBottomBar = currentRoute in listOf(
        Routes.DASHBOARD, Routes.HISTORY, Routes.SETTINGS
    )

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                BottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Routes.DASHBOARD) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { scaffoldPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(scaffoldPadding),
        ) {
            // ... all composable destinations as before,
            // replacing Dashboard and MedicationAction placeholders
            // with actual screen composables
        }
    }
}
```

**Dashboard composable destination:**
```kotlin
composable(Routes.DASHBOARD) {
    DashboardScreen(
        onNavigateToHistory = { navController.navigate(Routes.HISTORY) },
        onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
    )
}
```

**MedicationAction composable destination:**
```kotlin
composable(
    route = Routes.MEDICATION_ACTION,
    arguments = listOf(
        navArgument("medicationId") { type = NavType.LongType },
        navArgument("scheduledTimeEpoch") { type = NavType.LongType },
    ),
    deepLinks = listOf(
        navDeepLink {
            uriPattern = "dosecue://dose/{medicationId}/{scheduledTimeEpoch}"
        },
    ),
) {
    MedicationActionScreen(
        onNavigateBack = {
            if (!navController.popBackStack()) {
                navController.navigate(Routes.DASHBOARD) {
                    popUpTo(0) { inclusive = true }
                }
            }
        },
    )
}
```

---

## 8. Error Handling and Edge Cases

| Scenario | Handling |
|---|---|
| No medications configured | Dashboard shows empty state with link to Settings |
| Medication deleted while viewing dashboard | Flow-based state automatically removes it from the list |
| Deep link to deleted medication | `MedicationActionScreen` shows "Medication not found" message |
| Deep link when app is killed | Navigation-Compose restores the deep link destination on cold start |
| Midnight rollover while dashboard is open | `today` is captured once in ViewModel init. User must reopen the app for the next day. Acceptable for v1. |
| Multiple medications at the same time | Each gets its own card in the Due Soon section. Individual confirmation required (per spec). |
| Mark as taken for a dose with no log yet | `markAsTaken` creates a PENDING log first, then updates to TAKEN |

---

## 9. Verification Criteria

1. **Build:** `./gradlew assembleDebug` succeeds
2. **Dashboard:** Shows correct sections based on medication schedules and current time
3. **Progress bar:** Updates when doses are marked as taken
4. **Mark as Taken:** Tapping "Mark as Taken" on a Due Soon item moves it to Completed
5. **Notification deep link:** Tapping a notification opens MedicationActionScreen with correct medication
6. **TAKEN button:** Tapping TAKEN on the action screen logs the dose and returns to dashboard
7. **Bottom nav:** Dashboard, History, Settings tabs work; History and Settings show placeholders
8. **Empty state:** Dashboard with no medications shows appropriate message
9. **Real-time:** Adding a medication (from Settings > Medication List > Add) and returning to dashboard shows the new medication's scheduled doses

---

## 10. Dependency on Other Phases

**Contracts this phase establishes that later phases consume:**

| Contract | Consumed By |
|---|---|
| `BottomNavBar` composable | Phases 5, 6 (same bottom bar across main screens) |
| `DoseProgressBar` composable | Phase 5 (could reuse in history) |
| `DashboardDoseItem` data class | Reference for Phase 5 adherence calculation |
| Bottom nav scaffold pattern in `DoseCueNavGraph` | Phases 5, 6 (plug in actual screens) |

**Do not change after this phase without updating dependents:**
- `DashboardScreen` callback signatures
- `BottomNavBar` route references
- `MedicationActionScreen` deep link handling
