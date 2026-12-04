package com.ip.dosecue.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.ip.dosecue.core.model.Frequency

@Composable
@ReadOnlyComposable // only reads resources/theme: no restartable group needed
fun Frequency.label(): String = stringResource(
    when (this) {
        Frequency.DAILY -> R.string.frequency_daily
        Frequency.TWICE_DAILY -> R.string.frequency_twice_daily
        Frequency.EVERY_OTHER_DAY -> R.string.frequency_every_other_day
        Frequency.WEEKLY -> R.string.frequency_weekly
        Frequency.CUSTOM -> R.string.frequency_custom
    },
)
