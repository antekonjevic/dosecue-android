package com.ip.dosecue.feature.settings

import android.net.Uri
import app.cash.turbine.test
import com.ip.dosecue.core.common.AppInfo
import com.ip.dosecue.core.data.export.DataExporter
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.ScheduledDose
import com.ip.dosecue.core.testing.FakeTimeProvider
import com.ip.dosecue.core.testing.MainDispatcherRule
import com.ip.dosecue.core.testing.repository.FakeDoseLogRepository
import com.ip.dosecue.core.testing.repository.FakeMedicationRepository
import com.ip.dosecue.core.testing.repository.FakeUserPreferencesRepository
import com.ip.dosecue.feature.settings.export.ExportFileWriter
import io.mockk.mockk
import java.io.IOException
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val time = FakeTimeProvider(start = LocalDateTime.of(2026, 3, 10, 12, 0))
    private val preferences = FakeUserPreferencesRepository()
    private val doseLogs = FakeDoseLogRepository()

    /**
     * Records what would be written; `android.net.Uri` is only a stub on the JVM, so hand back a mock.
     * The mock is created up front: MockK's first use bootstraps its agent, which on a cold CI runner
     * takes longer than Turbine's 3-second wall-clock timeout if it happens inside `awaitItem()`.
     */
    private class FakeExportFileWriter(private val fail: Boolean = false) : ExportFileWriter {
        val written = mutableListOf<String>()
        val uri: Uri = mockk()
        override suspend fun write(json: String): Uri {
            if (fail) throw IOException("disk full")
            written += json
            return uri
        }
    }

    private fun viewModel(writer: ExportFileWriter = FakeExportFileWriter()) = SettingsViewModel(
        userPreferencesRepository = preferences,
        doseLogRepository = doseLogs,
        medicationRepository = FakeMedicationRepository(),
        dataExporter = DataExporter(AppInfo("2.0"), time),
        exportFileWriter = writer,
        time = time,
        appInfo = AppInfo("2.0"),
    )

    @Test
    fun `shows version and time zone`() = runTest {
        val state = viewModel().uiState.value
        assertEquals("2.0", state.appVersion)
        assertEquals("Z", state.timezoneId)
    }

    @Test
    fun `quiet hours are saved as one change`() = runTest {
        val vm = viewModel()
        vm.onQuietHoursChanged(LocalTime.of(23, 30), LocalTime.of(6, 15))
        advanceUntilIdle()

        with(preferences.current) {
            assertEquals(listOf(23, 30, 6, 15), listOf(dndStartHour, dndStartMinute, dndEndHour, dndEndMinute))
        }
    }

    @Test
    fun `clearing history deletes dose logs and confirms`() = runTest {
        doseLogs.getOrCreatePending(ScheduledDose(1, LocalDateTime.of(2026, 3, 10, 8, 0)))
        val vm = viewModel()
        vm.onShowClearHistoryDialog()
        vm.onConfirmClearHistory()
        advanceUntilIdle()

        assertTrue(doseLogs.all.isEmpty())
        assertFalse(vm.uiState.value.showClearHistoryDialog)
        assertEquals(SettingsMessage.HISTORY_CLEARED, vm.uiState.value.message)
        vm.onMessageShown()
        assertEquals(null, vm.uiState.value.message)
    }

    @Test
    fun `export writes the JSON and hands it to the share sheet`() = runTest {
        val writer = FakeExportFileWriter()
        val vm = viewModel(writer)
        vm.exportReady.test {
            vm.onExportData()
            assertEquals(writer.uri, awaitItem())
        }
        assertTrue(writer.written.single().contains("\"appVersion\": \"2.0\""))
        assertFalse(vm.uiState.value.isExporting)
    }

    @Test
    fun `a failed export tells the user instead of failing silently`() = runTest {
        val vm = viewModel(FakeExportFileWriter(fail = true))
        vm.onExportData()
        advanceUntilIdle()

        assertEquals(SettingsMessage.EXPORT_FAILED, vm.uiState.value.message)
        assertFalse(vm.uiState.value.isExporting)
    }
}
