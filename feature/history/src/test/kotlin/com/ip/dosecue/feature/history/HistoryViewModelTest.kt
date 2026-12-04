package com.ip.dosecue.feature.history

import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.testing.FakeTimeProvider
import com.ip.dosecue.core.testing.MainDispatcherRule
import com.ip.dosecue.core.testing.repository.FakeDoseLogRepository
import com.ip.dosecue.core.testing.repository.FakeMedicationRepository
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

/**
 * Uses runCurrent(), not advanceUntilIdle(): the ViewModel watches for midnight via
 * TimeProvider.currentDate(), a ticker that always has a pending delay, so "until idle" never comes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 3, 10)
    private val medication = Medication(
        id = 1,
        name = "Ibuprofen",
        dosage = "200 mg",
        frequency = Frequency.DAILY,
        times = listOf(LocalTime.of(8, 0)),
        daysOfWeek = emptySet(),
        startDate = LocalDate.of(2026, 1, 1),
        endDate = null,
        notes = "",
    )
    private val doseLogs = FakeDoseLogRepository()

    // `by lazy`: JUnit initialises properties before rules run. Creating the ViewModel eagerly
    // would happen before MainDispatcherRule installs the test dispatcher.
    private val viewModel by lazy {
        HistoryViewModel(doseLogs, FakeMedicationRepository(medication), FakeTimeProvider(start = today.atTime(12, 0)))
    }

    private fun log(status: DoseStatus, date: LocalDate = today, time: LocalTime = LocalTime.of(8, 0)) =
        DoseLog(medicationId = 1, scheduledDate = date, scheduledTime = time, status = status, actionTimestamp = null)

    /** uiState is `stateIn(WhileSubscribed)`: it only computes while someone collects it. */
    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun `no logs means 0 percent and 7 empty days`() = runTest {
        collectUiState()
        runCurrent()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(0, state.weeklyAdherencePercent)
        assertEquals((6L downTo 0L).map { today.minusDays(it) }, state.dailySummaries.map { it.date })
    }

    @Test
    fun `adherence is taken over resolved doses, ignoring pending and snoozed`() = runTest {
        doseLogs.setLogs(
            listOf(
                log(DoseStatus.TAKEN, time = LocalTime.of(8, 0)),
                log(DoseStatus.TAKEN, time = LocalTime.of(12, 0)),
                log(DoseStatus.TAKEN, time = LocalTime.of(14, 0)),
                log(DoseStatus.SKIPPED, time = LocalTime.of(18, 0)),
                log(DoseStatus.MISSED, time = LocalTime.of(20, 0)),
                log(DoseStatus.PENDING, time = LocalTime.of(21, 0)),
                log(DoseStatus.SNOOZED, time = LocalTime.of(22, 0)),
            ),
        )
        collectUiState()
        runCurrent()

        assertEquals(60, viewModel.uiState.value.weeklyAdherencePercent) // 3 of 5 resolved
    }

    @Test
    fun `weekly and monthly windows differ`() = runTest {
        doseLogs.setLogs(
            listOf(
                log(DoseStatus.TAKEN),
                log(DoseStatus.MISSED, date = today.minusDays(20)),
            ),
        )
        collectUiState()
        runCurrent()

        assertEquals(100, viewModel.uiState.value.weeklyAdherencePercent)
        assertEquals(50, viewModel.uiState.value.monthlyAdherencePercent)
    }

    @Test
    fun `tapping a day expands it with medication names, tapping again collapses`() = runTest {
        doseLogs.setLogs(listOf(log(DoseStatus.TAKEN)))
        collectUiState()

        viewModel.onDayTapped(today)
        runCurrent()
        assertEquals(today, viewModel.uiState.value.expandedDate)
        assertEquals("Ibuprofen", viewModel.uiState.value.expandedDateLogs.single().medication?.name)

        viewModel.onDayTapped(today)
        runCurrent()
        assertNull(viewModel.uiState.value.expandedDate)
    }

    @Test
    fun `editing a dose updates the expanded day by itself`() = runTest {
        // Regression: the screen used to collapse and re-expand the day to force a reload.
        doseLogs.setLogs(listOf(log(DoseStatus.MISSED)))
        collectUiState()
        viewModel.onDayTapped(today)
        runCurrent()

        val entry = viewModel.uiState.value.expandedDateLogs.single().doseLog
        viewModel.onEditDoseLog(entry)
        viewModel.onConfirmEdit(entry, DoseStatus.TAKEN)
        runCurrent()

        assertEquals(DoseStatus.TAKEN, viewModel.uiState.value.expandedDateLogs.single().doseLog.status)
        assertNull(viewModel.uiState.value.editingDoseLog)
        assertEquals(100, viewModel.uiState.value.weeklyAdherencePercent)
    }
}
