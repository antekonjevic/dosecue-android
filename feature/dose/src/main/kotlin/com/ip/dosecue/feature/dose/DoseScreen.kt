package com.ip.dosecue.feature.dose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ip.dosecue.core.designsystem.rememberTimeFormatter
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.designsystem.theme.statusColors
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay

/** How long the "taken" button pulse plays before the screen closes. */
private const val TAKEN_FEEDBACK_MILLIS = 300

/** Stateful entry point: connects [DoseViewModel] and leaves once the user has acted. */
@Composable
fun DoseScreen(onNavigateBack: () -> Unit, viewModel: DoseViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // The effect below outlives recompositions; always call the latest callback, not the first one.
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)

    // One place decides when to leave: after a short confirmation for "taken", immediately otherwise.
    LaunchedEffect(uiState.completedAction) {
        when (uiState.completedAction) {
            null -> Unit

            DoseAction.TAKEN -> {
                delay(TAKEN_FEEDBACK_MILLIS.toLong())
                currentOnNavigateBack()
            }

            DoseAction.SKIPPED, DoseAction.SNOOZED -> currentOnNavigateBack()
        }
    }

    DoseContent(
        uiState = uiState,
        onTake = viewModel::onTaken,
        onSkip = viewModel::onSkipped,
        onSnooze = viewModel::onSnoozed,
    )
}

/** Stateless UI: everything it shows comes from [uiState], so it previews and tests without Hilt. */
@Composable
internal fun DoseContent(
    uiState: DoseUiState,
    onTake: () -> Unit,
    onSkip: () -> Unit,
    onSnooze: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val medication = uiState.medication
    when {
        uiState.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        medication == null -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.dose_not_found))
        }

        else -> Column(
            modifier = modifier
                .fillMaxSize()
                // No top bar here, so keep content clear of the status and navigation bars ourselves.
                .safeDrawingPadding()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            DoseDetails(medication, uiState.scheduledTime)
            Spacer(Modifier.height(48.dp))
            DoseActionButtons(
                takenPressed = uiState.completedAction == DoseAction.TAKEN,
                onTake = onTake,
                onSkip = onSkip,
                onSnooze = onSnooze,
            )
            if (uiState.todayTotalCount > 0) {
                Spacer(Modifier.height(32.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.dose_today_progress,
                        uiState.todayTotalCount,
                        uiState.todayCompletedCount,
                        uiState.todayTotalCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DoseDetails(medication: Medication, scheduledTime: LocalTime?) {
    val timeFormatter = rememberTimeFormatter()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (scheduledTime != null) {
            Text(
                text = scheduledTime.format(timeFormatter),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(24.dp))
        }
        Text(medication.name, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = medication.dosage,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (medication.notes.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = medication.notes,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DoseActionButtons(takenPressed: Boolean, onTake: () -> Unit, onSkip: () -> Unit, onSnooze: () -> Unit) {
    // A brief pulse confirms "taken" before the screen closes.
    val scale by animateFloatAsState(
        targetValue = if (takenPressed) 1.15f else 1f,
        animationSpec = tween(durationMillis = TAKEN_FEEDBACK_MILLIS),
        label = "takenScale",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Taken is the primary, largest target: it's what the user does most.
        Button(
            onClick = onTake,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .scale(scale),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.statusColors.takenContainer,
                contentColor = MaterialTheme.statusColors.onTakenContainer,
            ),
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.dose_action_taken), style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(
            onClick = onSkip,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.dose_action_skip), style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onSnooze,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(stringResource(R.string.dose_action_snooze), style = MaterialTheme.typography.labelLarge)
        }
    }
}

private val previewMedication = Medication(
    id = 1,
    name = "Ibuprofen",
    dosage = "200 mg",
    frequency = Frequency.DAILY,
    times = listOf(LocalTime.of(8, 0)),
    daysOfWeek = emptySet(),
    startDate = LocalDate.of(2026, 1, 1),
    endDate = null,
    notes = "Take with food",
)

@Preview(showBackground = true)
@Composable
private fun DoseContentPreview() {
    DoseCueTheme {
        DoseContent(
            uiState = DoseUiState(
                isLoading = false,
                medication = previewMedication,
                scheduledTime = LocalTime.of(8, 0),
                todayCompletedCount = 2,
                todayTotalCount = 5,
            ),
            onTake = {},
            onSkip = {},
            onSnooze = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DoseContentNotFoundPreview() {
    DoseCueTheme {
        DoseContent(uiState = DoseUiState(isLoading = false), onTake = {}, onSkip = {}, onSnooze = {})
    }
}
