package com.ip.dosecue.core.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * Stored key names are part of the on-disk format: renaming one silently resets that setting.
 * Keys removed in v2 (sound_enabled, vibration_enabled, notification_tone_uri) may still exist in
 * old files; they're simply ignored.
 */
object PreferenceKeys {
    val SNOOZE_DURATION_MINUTES = intPreferencesKey("snooze_duration_minutes")
    val DND_START_HOUR = intPreferencesKey("dnd_start_hour")
    val DND_START_MINUTE = intPreferencesKey("dnd_start_minute")
    val DND_END_HOUR = intPreferencesKey("dnd_end_hour")
    val DND_END_MINUTE = intPreferencesKey("dnd_end_minute")
    val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
}
