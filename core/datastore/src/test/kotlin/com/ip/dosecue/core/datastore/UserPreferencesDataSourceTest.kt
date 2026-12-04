package com.ip.dosecue.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.ip.dosecue.core.model.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** DataStore is plain Kotlin + files, so the real thing runs on the JVM against a temp file. */
class UserPreferencesDataSourceTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun TestScope.dataStore() = PreferenceDataStoreFactory.create(
        scope = backgroundScope, // runs on the test scheduler and is cancelled when the test ends
        produceFile = { tmp.newFile("prefs.preferences_pb").also { it.delete() } },
    )

    @Test
    fun `a fresh install reads the defaults`() = runTest {
        assertEquals(UserPreferences(), UserPreferencesDataSource(dataStore()).userPreferences.first())
    }

    @Test
    fun `writes are read back`() = runTest {
        val source = UserPreferencesDataSource(dataStore())
        source.setSnoozeDuration(30)
        source.setDndWindow(23, 30, 6, 15)
        source.setOnboardingComplete()

        val prefs = source.userPreferences.first()
        assertEquals(30, prefs.snoozeDurationMinutes)
        assertEquals(listOf(23, 30, 6, 15), listOf(prefs.dndStartHour, prefs.dndStartMinute, prefs.dndEndHour, prefs.dndEndMinute))
        assertEquals(true, prefs.onboardingComplete)
    }

    @Test
    fun `keys from older versions are ignored rather than breaking reads`() = runTest {
        // v1 stored sound/vibration/tone settings; those keys may still be in users' files.
        val store = dataStore()
        store.edit { it[booleanPreferencesKey("sound_enabled")] = false }
        assertEquals(UserPreferences(), UserPreferencesDataSource(store).userPreferences.first())
    }
}
