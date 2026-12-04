# Phase 5: History and Adherence

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Implement the history screen showing weekly/monthly adherence statistics, a 7-day bar chart, expandable daily dose detail, and the ability to edit past dose statuses.

**Prerequisites:** Phase 0-4 complete (navigation, data layer, dashboard, bottom nav).

**Deliverables:**
- `HistoryScreen` with adherence percentages, 7-day bar chart, and expandable day details
- `HistoryViewModel` computing adherence from DoseLog data
- `EditDoseDialog` for changing past dose statuses
- Integration into the bottom navigation bar (replacing History placeholder)

---

## 2. Dependencies and Build Changes

No new dependencies. All required libraries are configured from prior phases.

---

## 3. File Manifest

All source files under `app/app/src/main/java/com/ip/dosecue/`.

| File Path | Action | Purpose |
|---|---|---|
| `ui/history/HistoryScreen.kt` | CREATE | History screen composable with stats, chart, and detail list |
| `ui/history/HistoryViewModel.kt` | CREATE | ViewModel computing adherence data |
| `ui/history/HistoryUiState.kt` | CREATE | UI state data classes |
| `ui/history/EditDoseDialog.kt` | CREATE | Dialog for editing a past dose log entry |
| `ui/history/AdherenceBarChart.kt` | CREATE | 7-day visual bar chart composable |
| `ui/navigation/DoseCueNavGraph.kt` | MODIFY | Replace History placeholder with actual screen |

---

## 4. Data Contracts

### 4.1 HistoryUiState

**File:** `ui/history/HistoryUiState.kt`

```kotlin
package com.ip.dosecue.ui.history

import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.db.Medication
import java.time.LocalDate

data class HistoryUiState(
    val isLoading: Boolean = true,
    val weeklyAdherencePercent: Int = 0,
    val monthlyAdherencePercent: Int = 0,
    val dailySummaries: List<DailySummary> = emptyList(),
    val expandedDate: LocalDate? = null,
    val expandedDateLogs: List<DoseLogWithMedication> = emptyList(),
    val editingDoseLog: DoseLog? = null,
)

data class DailySummary(
    val date: LocalDate,
    val takenCount: Int,
    val totalCount: Int,
) {
    val adherencePercent: Int
        get() = if (totalCount > 0) (takenCount * 100) / totalCount else 0
}

data class DoseLogWithMedication(
    val doseLog: DoseLog,
    val medication: Medication?,
)
```

---

## 5. Architecture Diagram

```mermaid
flowchart TD
    subgraph data [Data Layer]
        LogRepo["DoseLogRepository"]
        MedRepo["MedicationRepository"]
    end

    subgraph vm [HistoryViewModel]
        LoadWeek["Load last 7 days of logs"]
        LoadMonth["Load last 30 days of logs"]
        Aggregate["Aggregate by date:\ntaken / total"]
        CalcPercent["Calculate weekly %\nand monthly %"]
        State["HistoryUiState"]
    end

    subgraph ui [HistoryScreen]
        Stats["Weekly / Monthly %"]
        BarChart["AdherenceBarChart\n7-day bars"]
        DayDetail["Expandable day detail"]
        EditDialog["EditDoseDialog"]
    end

    LogRepo --> LoadWeek
    LogRepo --> LoadMonth
    MedRepo --> DayDetail
    LoadWeek --> Aggregate
    LoadMonth --> CalcPercent
    Aggregate --> State
    CalcPercent --> State
    State --> Stats
    State --> BarChart
    State --> DayDetail
    DayDetail --> EditDialog
```

---

## 6. Detailed Component Specifications

### 6.1 HistoryViewModel

**File:** `ui/history/HistoryViewModel.kt`

```kotlin
package com.ip.dosecue.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.data.repository.DoseLogRepository
import com.ip.dosecue.data.repository.MedicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val doseLogRepository: DoseLogRepository,
    private val medicationRepository: MedicationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    private val today = LocalDate.now()
    private val weekStart = today.minusDays(6) // Last 7 days including today
    private val monthStart = today.minusDays(29) // Last 30 days including today

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            doseLogRepository.getByDateRange(monthStart, today).collect { logs ->
                val weekLogs = logs.filter { !it.scheduledDate.isBefore(weekStart) }

                val dailySummaries = buildDailySummaries(weekLogs)
                val weeklyPercent = calculateAdherence(weekLogs)
                val monthlyPercent = calculateAdherence(logs)

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        weeklyAdherencePercent = weeklyPercent,
                        monthlyAdherencePercent = monthlyPercent,
                        dailySummaries = dailySummaries,
                    )
                }
            }
        }
    }

    fun onDayTapped(date: LocalDate) {
        val currentExpanded = _uiState.value.expandedDate
        if (currentExpanded == date) {
            _uiState.update { it.copy(expandedDate = null, expandedDateLogs = emptyList()) }
            return
        }

        viewModelScope.launch {
            val logs = doseLogRepository.getByDateRange(date, date).first()
            val logsWithMeds = logs.map { log ->
                DoseLogWithMedication(
                    doseLog = log,
                    medication = medicationRepository.getById(log.medicationId),
                )
            }
            _uiState.update {
                it.copy(expandedDate = date, expandedDateLogs = logsWithMeds)
            }
        }
    }

    fun onEditDoseLog(doseLog: DoseLog) {
        _uiState.update { it.copy(editingDoseLog = doseLog) }
    }

    fun onDismissEdit() {
        _uiState.update { it.copy(editingDoseLog = null) }
    }

    fun onConfirmEdit(doseLog: DoseLog, newStatus: DoseStatus) {
        viewModelScope.launch {
            doseLogRepository.updateStatus(
                doseLog.id,
                newStatus,
                System.currentTimeMillis(),
            )
            _uiState.update { it.copy(editingDoseLog = null) }
            // Reload expanded day
            val expandedDate = _uiState.value.expandedDate
            if (expandedDate != null) {
                onDayTapped(expandedDate)
                onDayTapped(expandedDate) // tap twice to close and reopen (refresh)
            }
        }
    }

    private fun buildDailySummaries(logs: List<DoseLog>): List<DailySummary> {
        val grouped = logs.groupBy { it.scheduledDate }
        return (0L..6L).map { daysAgo ->
            val date = today.minusDays(6 - daysAgo)
            val dayLogs = grouped[date] ?: emptyList()
            val taken = dayLogs.count { it.status == DoseStatus.TAKEN }
            val total = dayLogs.size
            DailySummary(date = date, takenCount = taken, totalCount = total)
        }
    }

    private fun calculateAdherence(logs: List<DoseLog>): Int {
        if (logs.isEmpty()) return 0
        val resolved = logs.filter {
            it.status == DoseStatus.TAKEN ||
                it.status == DoseStatus.SKIPPED ||
                it.status == DoseStatus.MISSED
        }
        if (resolved.isEmpty()) return 0
        val taken = resolved.count { it.status == DoseStatus.TAKEN }
        return (taken * 100) / resolved.size
    }
}
```

**Adherence calculation:**
- Only counts resolved doses (TAKEN, SKIPPED, MISSED). PENDING and SNOOZED are excluded.
- `adherence = taken / (taken + skipped + missed) * 100`
- This means skipping a dose counts against adherence, same as missing it. Per spec: "just facts".

### 6.2 HistoryScreen

**File:** `ui/history/HistoryScreen.kt`

```kotlin
package com.ip.dosecue.ui.history

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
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
import com.ip.dosecue.ui.theme.StatusSkipped
import com.ip.dosecue.ui.theme.StatusTaken
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Adherence") })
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Adherence stats
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        AdherenceStat(
                            label = "This Week",
                            percent = uiState.weeklyAdherencePercent,
                        )
                        AdherenceStat(
                            label = "This Month",
                            percent = uiState.monthlyAdherencePercent,
                        )
                    }
                }

                // 7-day bar chart
                item {
                    Text(
                        text = "LAST 7 DAYS",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    AdherenceBarChart(
                        dailySummaries = uiState.dailySummaries,
                        expandedDate = uiState.expandedDate,
                        onDayTapped = { viewModel.onDayTapped(it) },
                    )
                }

                // Expanded day detail
                if (uiState.expandedDate != null && uiState.expandedDateLogs.isNotEmpty()) {
                    item {
                        val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d")
                        Text(
                            text = uiState.expandedDate!!.format(dateFormatter),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    items(uiState.expandedDateLogs) { logWithMed ->
                        DoseLogItem(
                            logWithMed = logWithMed,
                            onEdit = { viewModel.onEditDoseLog(logWithMed.doseLog) },
                        )
                    }
                }

                // Edit past doses link
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap a day above to view and edit individual doses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    // Edit dose dialog
    uiState.editingDoseLog?.let { doseLog ->
        EditDoseDialog(
            doseLog = doseLog,
            onDismiss = { viewModel.onDismissEdit() },
            onConfirm = { newStatus -> viewModel.onConfirmEdit(doseLog, newStatus) },
        )
    }
}

@Composable
private fun AdherenceStat(
    label: String,
    percent: Int,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DoseLogItem(
    logWithMed: DoseLogWithMedication,
    onEdit: () -> Unit,
) {
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
    val statusLabel = when (logWithMed.doseLog.status) {
        DoseStatus.TAKEN -> "Taken"
        DoseStatus.SKIPPED -> "Skipped"
        DoseStatus.MISSED -> "Missed"
        DoseStatus.PENDING -> "Pending"
        DoseStatus.SNOOZED -> "Snoozed"
    }
    val statusColor = when (logWithMed.doseLog.status) {
        DoseStatus.TAKEN -> StatusTaken
        else -> StatusSkipped
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = logWithMed.medication?.name ?: "Unknown",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = logWithMed.doseLog.scheduledTime.format(timeFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = statusColor,
            )
        }
    }
}
```

### 6.3 AdherenceBarChart

**File:** `ui/history/AdherenceBarChart.kt`

```kotlin
package com.ip.dosecue.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.ip.dosecue.ui.theme.StatusTaken
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun AdherenceBarChart(
    dailySummaries: List<DailySummary>,
    expandedDate: LocalDate?,
    onDayTapped: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        dailySummaries.forEach { summary ->
            val fraction = if (summary.totalCount > 0) {
                summary.takenCount.toFloat() / summary.totalCount
            } else {
                0f
            }
            val isExpanded = summary.date == expandedDate
            val dayLabel = summary.date.dayOfWeek
                .getDisplayName(TextStyle.SHORT, Locale.getDefault())

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onDayTapped(summary.date) }
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Count label
                Text(
                    text = "${summary.takenCount}/${summary.totalCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Bar
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (isExpanded) MaterialTheme.colorScheme.primary
                                else StatusTaken
                            ),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Day label
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isExpanded) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
```

### 6.4 EditDoseDialog

**File:** `ui/history/EditDoseDialog.kt`

```kotlin
package com.ip.dosecue.ui.history

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.model.DoseStatus
import java.time.format.DateTimeFormatter

@Composable
fun EditDoseDialog(
    doseLog: DoseLog,
    onDismiss: () -> Unit,
    onConfirm: (DoseStatus) -> Unit,
) {
    var selectedStatus by remember { mutableStateOf(doseLog.status) }
    val editableStatuses = listOf(DoseStatus.TAKEN, DoseStatus.SKIPPED, DoseStatus.MISSED)
    val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Dose") },
        text = {
            Column {
                Text(
                    text = "Scheduled: ${doseLog.scheduledDate} at ${doseLog.scheduledTime.format(timeFormatter)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Status:",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                editableStatuses.forEach { status ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        RadioButton(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = status },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (status) {
                                DoseStatus.TAKEN -> "Taken"
                                DoseStatus.SKIPPED -> "Skipped"
                                DoseStatus.MISSED -> "Missed"
                                else -> status.name
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selectedStatus) },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
```

---

## 7. Navigation Changes

Replace the History placeholder in `DoseCueNavGraph`:

```kotlin
composable(Routes.HISTORY) {
    HistoryScreen()
}
```

No navigation arguments needed. The History screen is a top-level destination accessible via bottom nav.

---

## 8. Error Handling and Edge Cases

| Scenario | Handling |
|---|---|
| No dose logs exist | All percentages show 0%. Bar chart shows empty bars. No expanded detail. |
| Day with 0 scheduled doses | That day shows 0/0 in the bar chart with 0-height bar. |
| Medication deleted but logs remain | `DoseLogWithMedication.medication` will be null. Display "Unknown" as medication name. |
| Edit changes adherence | Changing a MISSED dose to TAKEN immediately updates percentages when the Flow re-emits. |
| PENDING/SNOOZED doses in history | Excluded from adherence calculation. They represent unresolved doses (today or future). |

---

## 9. Verification Criteria

1. **Build:** `./gradlew assembleDebug` succeeds
2. **History tab:** Tapping History in bottom nav shows the history screen
3. **Adherence stats:** Weekly and monthly percentages display correctly based on logged doses
4. **Bar chart:** 7 bars corresponding to last 7 days. Bar height proportional to taken/total. Count labels visible.
5. **Day expansion:** Tapping a bar expands to show individual dose logs for that day
6. **Edit dose:** Tapping a dose log in the expanded view opens the edit dialog. Changing status and saving updates the log.
7. **No judgement:** Skipped and missed doses use gray color, not red
8. **Empty state:** With no logs, screen shows 0% and empty bars

---

## 10. Dependency on Other Phases

**Contracts this phase establishes that later phases consume:**

| Contract | Consumed By |
|---|---|
| `HistoryScreen` composable | Phase 6 (Settings navigates to history via bottom nav) |
| Adherence calculation logic | Phase 8 (unit tests) |
| `EditDoseDialog` pattern | Reference for Phase 7 (accessibility audit of dialog) |

**Do not change after this phase without updating dependents:**
- `HistoryScreen` composable signature (stateless, no callbacks needed)
- Adherence formula: `taken / (taken + skipped + missed)`
