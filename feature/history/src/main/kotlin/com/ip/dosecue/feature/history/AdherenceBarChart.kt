package com.ip.dosecue.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.ip.dosecue.core.designsystem.theme.statusColors
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
internal fun AdherenceBarChart(
    dailySummaries: List<DailySummary>,
    expandedDate: LocalDate?,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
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
            val dayLabel = summary.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            val barDescription = pluralStringResource(
                R.plurals.history_bar_description,
                summary.totalCount,
                summary.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                summary.takenCount,
                summary.totalCount,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    // Role + label: TalkBack says "Monday: 2 of 3 doses taken, button, double-tap to show doses".
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.history_bar_action),
                        onClick = { onDayClick(summary.date) },
                    )
                    .padding(horizontal = 4.dp)
                    .clearAndSetSemantics { contentDescription = barDescription },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${summary.takenCount}/${summary.totalCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(4.dp))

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
                                if (isExpanded) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.statusColors.takenGraphic
                                },
                            ),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isExpanded) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}
