package com.ip.dosecue.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.ip.dosecue.core.designsystem.theme.statusColors
import com.ip.dosecue.core.model.DoseStatus

/** The user-facing name of a [DoseStatus], in one place for every screen. */
@Composable
@ReadOnlyComposable // only reads resources/theme: no restartable group needed
fun DoseStatus.label(): String = stringResource(
    when (this) {
        DoseStatus.PENDING -> R.string.dose_status_pending
        DoseStatus.TAKEN -> R.string.dose_status_taken
        DoseStatus.SKIPPED -> R.string.dose_status_skipped
        DoseStatus.MISSED -> R.string.dose_status_missed
        DoseStatus.SNOOZED -> R.string.dose_status_snoozed
    },
)

/**
 * Text colour for a status. Only "taken" is highlighted; skipped and missed doses deliberately
 * use neutral colours so the app informs rather than scolds.
 */
@Composable
@ReadOnlyComposable // only reads resources/theme: no restartable group needed
fun DoseStatus.textColor(): Color = if (this ==
    DoseStatus.TAKEN
) {
    MaterialTheme.statusColors.takenText
} else {
    MaterialTheme.colorScheme.onSurfaceVariant
}
