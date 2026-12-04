package com.ip.dosecue.core.designsystem

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.time.format.DateTimeFormatter

/**
 * Time-of-day formatter that follows the user's 12/24-hour system setting and locale.
 * Use this instead of a hardcoded pattern like "h:mm a", which forces 12-hour English times.
 */
@Composable
fun rememberTimeFormatter(): DateTimeFormatter {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(context)
    return remember(locale, is24Hour) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hma"), locale)
    }
}

/**
 * Date formatter from a *skeleton* (which fields to show, e.g. "EEEEMMMd" = weekday, month, day).
 * Android picks the correct order and punctuation for the locale ("Friday, Feb 13" vs "Freitag, 13. Feb.").
 */
@Composable
fun rememberDateFormatter(skeleton: String): DateTimeFormatter {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
}
