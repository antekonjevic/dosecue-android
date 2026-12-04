package com.ip.dosecue.feature.dashboard

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ip.dosecue.core.designsystem.rememberTimeFormatter
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.ui.DoseProgressBar
import com.ip.dosecue.core.ui.ExactAlarmBanner
import com.ip.dosecue.core.ui.label
import com.ip.dosecue.core.ui.textColor
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun DashboardScreen(onAddMedication: () -> Unit, viewModel: DashboardViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardContent(uiState = uiState, onTakeDose = viewModel::markAsTaken, onAddMedication = onAddMedication)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardContent(
    uiState: DashboardUiState,
    onTakeDose: (DashboardDoseItem) -> Unit,
    onAddMedication: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.dashboard_title)) })
        ExactAlarmBanner(modifier = Modifier.padding(horizontal = 16.dp))
        when {
            uiState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            uiState.totalCount == 0 -> EmptyDashboard(onAddMedication)

            else -> DoseList(uiState, onTakeDose)
        }
    }
}

@Composable
private fun DoseList(uiState: DashboardUiState, onTakeDose: (DashboardDoseItem) -> Unit) {
    // Theme values must be read in a composable, not inside the LazyColumn builder below.
    val dueTitleColor = MaterialTheme.colorScheme.primary
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "progress") {
            DoseProgressBar(completed = uiState.completedCount, total = uiState.totalCount)
            Spacer(Modifier.height(16.dp))
        }
        doseSection(R.string.dashboard_section_due, uiState.dueSoon, dueTitleColor) { item ->
            DueSoonCard(item, onTakeDose = { onTakeDose(item) })
        }
        doseSection(R.string.dashboard_section_completed, uiState.completed) { CompletedCard(it) }
        doseSection(R.string.dashboard_section_later, uiState.laterToday) { LaterTodayCard(it) }
    }
}

/** A titled group of dose cards; renders nothing when [items] is empty. */
private fun LazyListScope.doseSection(
    titleRes: Int,
    items: List<DashboardDoseItem>,
    titleColor: Color? = null,
    card: @Composable (DashboardDoseItem) -> Unit,
) {
    if (items.isEmpty()) return
    item(key = "header_$titleRes") {
        Text(
            text = stringResource(titleRes),
            style = MaterialTheme.typography.titleMedium,
            color = titleColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
            // Lets screen-reader users jump between sections.
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { heading() },
        )
    }
    // Stable keys (medication + time) keep cards' identity when they move between sections.
    items(items, key = { "${it.medication.id}_${it.scheduledTime}" }) { card(it) }
}

@Composable
private fun EmptyDashboard(onAddMedication: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.dashboard_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onAddMedication) { Text(stringResource(R.string.dashboard_empty_action)) }
        }
    }
}

@Composable
private fun DoseDetail(item: DashboardDoseItem, color: Color, style: androidx.compose.ui.text.TextStyle) {
    val time = item.scheduledTime.format(rememberTimeFormatter())
    Text(stringResource(R.string.dashboard_dose_detail, item.medication.dosage, time), style = style, color = color)
}

@Composable
private fun DueSoonCard(item: DashboardDoseItem, onTakeDose: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(item.medication.name, style = MaterialTheme.typography.titleMedium)
            DoseDetail(item, MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.typography.bodyMedium)
            if (item.medication.notes.isNotBlank()) {
                Text(
                    text = item.medication.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onTakeDose,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(stringResource(R.string.dashboard_mark_taken), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CompletedCard(item: DashboardDoseItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.medication.name, style = MaterialTheme.typography.bodyLarge)
                DoseDetail(item, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.typography.bodySmall)
            }
            Text(item.status.label(), style = MaterialTheme.typography.labelMedium, color = item.status.textColor())
        }
    }
}

@Composable
private fun LaterTodayCard(item: DashboardDoseItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(item.medication.name, style = MaterialTheme.typography.bodyLarge)
            DoseDetail(item, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview(showBackground = true, heightDp = 700)
@Composable
private fun DashboardContentPreview() {
    fun previewItem(name: String, hour: Int, status: DoseStatus) = DashboardDoseItem(
        medication = Medication(
            id = name.hashCode().toLong(),
            name = name,
            dosage = "1 tablet",
            frequency = Frequency.DAILY,
            times = listOf(LocalTime.of(hour, 0)),
            daysOfWeek = emptySet(),
            startDate = LocalDate.of(2026, 1, 1),
            endDate = null,
            notes = "",
        ),
        date = LocalDate.of(2026, 3, 10),
        scheduledTime = LocalTime.of(hour, 0),
        doseLog = null,
        status = status,
    )
    DoseCueTheme {
        DashboardContent(
            uiState = DashboardUiState(
                isLoading = false,
                dueSoon = listOf(previewItem("Ibuprofen", 12, DoseStatus.PENDING)),
                completed = listOf(previewItem("Vitamin D", 8, DoseStatus.TAKEN)),
                laterToday = listOf(previewItem("Magnesium", 20, DoseStatus.PENDING)),
                completedCount = 1,
                totalCount = 3,
            ),
            onTakeDose = {},
            onAddMedication = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardEmptyPreview() {
    DoseCueTheme {
        DashboardContent(uiState = DashboardUiState(isLoading = false), onTakeDose = {}, onAddMedication = {})
    }
}
