package com.ip.dosecue.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ip.dosecue.core.designsystem.rememberDateFormatter
import com.ip.dosecue.core.designsystem.rememberTimeFormatter
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.ui.label
import com.ip.dosecue.core.ui.textColor
import java.time.LocalDate

@Composable
fun HistoryScreen(viewModel: HistoryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryContent(
        uiState = uiState,
        onDayClick = viewModel::onDayTapped,
        onEditDoseLog = viewModel::onEditDoseLog,
        onDismissEdit = viewModel::onDismissEdit,
        onConfirmEdit = viewModel::onConfirmEdit,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryContent(
    uiState: HistoryUiState,
    onDayClick: (LocalDate) -> Unit,
    onEditDoseLog: (DoseLog) -> Unit,
    onDismissEdit: () -> Unit,
    onConfirmEdit: (DoseLog, DoseStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.history_title)) })
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "stats") { AdherenceStats(uiState.weeklyAdherencePercent, uiState.monthlyAdherencePercent) }
                item(key = "chart") {
                    Text(
                        text = stringResource(R.string.history_last_7_days),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(8.dp))
                    AdherenceBarChart(
                        dailySummaries = uiState.dailySummaries,
                        expandedDate = uiState.expandedDate,
                        onDayClick = onDayClick,
                    )
                }
                val expandedDate = uiState.expandedDate
                if (expandedDate != null && uiState.expandedDateLogs.isNotEmpty()) {
                    item(key = "day_header") { DayHeader(expandedDate) }
                    items(uiState.expandedDateLogs, key = { it.doseLog.id }) { entry ->
                        DoseLogItem(entry, onEdit = { onEditDoseLog(entry.doseLog) })
                    }
                }
                item(key = "hint") {
                    Text(
                        text = stringResource(R.string.history_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    uiState.editingDoseLog?.let { doseLog ->
        EditDoseDialog(
            doseLog = doseLog,
            onDismiss = onDismissEdit,
            onConfirm = { newStatus -> onConfirmEdit(doseLog, newStatus) },
        )
    }
}

@Composable
private fun AdherenceStats(weeklyPercent: Int, monthlyPercent: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        AdherenceStat(stringResource(R.string.history_this_week), weeklyPercent)
        AdherenceStat(stringResource(R.string.history_this_month), monthlyPercent)
    }
}

@Composable
private fun AdherenceStat(label: String, percent: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.history_percent, percent),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayHeader(date: LocalDate) {
    Text(
        text = date.format(rememberDateFormatter("EEEEMMMd")),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun DoseLogItem(entry: DoseLogWithMedication, onEdit: () -> Unit) {
    val status = entry.doseLog.status
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = entry.medication?.name ?: stringResource(R.string.history_unknown_medication),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = entry.doseLog.scheduledTime.format(rememberTimeFormatter()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(status.label(), style = MaterialTheme.typography.labelMedium, color = status.textColor())
        }
    }
}

@Preview(showBackground = true, heightDp = 640)
@Composable
private fun HistoryContentPreview() {
    val today = LocalDate.of(2026, 3, 10)
    DoseCueTheme {
        HistoryContent(
            uiState = HistoryUiState(
                isLoading = false,
                weeklyAdherencePercent = 86,
                monthlyAdherencePercent = 91,
                dailySummaries = (6L downTo 0L).map { daysAgo ->
                    DailySummary(today.minusDays(daysAgo), takenCount = (3 - daysAgo % 2).toInt(), totalCount = 3)
                },
            ),
            onDayClick = {},
            onEditDoseLog = {},
            onDismissEdit = {},
            onConfirmEdit = { _, _ -> },
        )
    }
}
