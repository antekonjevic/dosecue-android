package com.ip.dosecue.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.designsystem.theme.statusColors

/** "2 of 5 doses done" with a bar. Announced as a single progress indicator by screen readers. */
@Composable
fun DoseProgressBar(completed: Int, total: Int, modifier: Modifier = Modifier) {
    val fraction = if (total > 0) completed.toFloat() / total else 0f
    val animatedFraction by animateFloatAsState(fraction, label = "doseProgress")
    val summary = pluralStringResource(R.plurals.dose_progress, total, completed, total)

    Column(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = summary
            progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
        },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(summary, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = stringResource(R.string.percent, (fraction * 100).toInt()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(8.dp))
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
                    .fillMaxWidth(animatedFraction)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.statusColors.takenGraphic),
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DoseProgressBarPreview() {
    DoseCueTheme { DoseProgressBar(completed = 2, total = 5) }
}
