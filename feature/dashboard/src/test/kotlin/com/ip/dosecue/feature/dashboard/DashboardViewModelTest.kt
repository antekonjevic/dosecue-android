package com.ip.dosecue.feature.dashboard

import com.ip.dosecue.core.domain.DoseActions
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import com.ip.dosecue.core.testing.FakeAlarmScheduler
import com.ip.dosecue.core.testing.FakeReminderNotifier
import com.ip.dosecue.core.testing.FakeTimeProvider
import com.ip.dosecue.core.testing.MainDispatcherRule
import com.ip.dosecue.core.testing.repository.FakeDoseLogRepository
import com.ip.dosecue.core.testing.repository.FakeMedicationRepository
import com.ip.dosecue.core.testing.repository.FakeUserPreferencesRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Uses runCurrent(), not advanceUntilIdle(): the ViewModel watches for midnight via
 * TimeProvider.currentDate(), a ticker that always has a pending delay, so "until idle" never comes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // 12:00 → due soon = [11:30, 14:00), overdue = before 11:30, later = from 14:00.
    private val time = FakeTimeProvider(start = LocalDateTime.of(2026, 3, 10, 12, 0))

    private fun medication(id: Long, vararg hours: Int, isActive: Boolean = true) = Medication(
        id = id,
        name = "Med $id",
        dosage = "1 tablet",
        frequency = Frequency.DAILY,
        times = hours.map { LocalTime.of(it, 0) },
        daysOfWeek = emptySet(),
        startDate = LocalDate.of(2026, 1, 1),
        endDate = null,
        notes = "",
        isActive = isActive,
    )

    private val doseLogs = FakeDoseLogRepository(clock = time::now)
    private val scheduler = FakeAlarmScheduler()

    private fun viewModel(vararg meds: Medication) = DashboardViewModel(
        medicationRepository = FakeMedicationRepository(*meds),
        doseLogRepository = doseLogs,
        doseActions = DoseActions(doseLogs, FakeUserPreferencesRepository(), scheduler, FakeReminderNotifier(), time),
        time = time,
    )

    private fun TestScope.collect(vm: DashboardViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
    }

    @Test
    fun `doses are grouped into overdue-or-due, later and completed`() = runTest {
        val vm = viewModel(medication(1, 8, 12, 20))
        doseLogs.updateStatus(doseLogs.getOrCreatePending(ScheduledDose(1, LocalDateTime.of(2026, 3, 10, 8, 0))).id, DoseStatus.TAKEN)
        collect(vm)
        runCurrent()

        val state = vm.uiState.value
        assertEquals(listOf(LocalTime.of(12, 0)), state.dueSoon.map { it.scheduledTime })
        assertEquals(listOf(LocalTime.of(20, 0)), state.laterToday.map { it.scheduledTime })
        assertEquals(listOf(LocalTime.of(8, 0)), state.completed.map { it.scheduledTime })
        assertEquals(1, state.completedCount)
        assertEquals(3, state.totalCount)
    }

    @Test
    fun `an untaken earlier dose shows as due, not silently skipped`() = runTest {
        val vm = viewModel(medication(1, 9))
        collect(vm)
        runCurrent()
        assertEquals(listOf(LocalTime.of(9, 0)), vm.uiState.value.dueSoon.map { it.scheduledTime })
    }

    @Test
    fun `inactive medications are not shown`() = runTest {
        val vm = viewModel(medication(1, 12), medication(2, 12, isActive = false))
        collect(vm)
        runCurrent()
        assertEquals(1, vm.uiState.value.totalCount)
    }

    @Test
    fun `mark as taken records the dose and moves it to completed`() = runTest {
        val vm = viewModel(medication(1, 12))
        collect(vm)
        runCurrent()

        vm.markAsTaken(vm.uiState.value.dueSoon.single())
        runCurrent()

        assertEquals(DoseStatus.TAKEN, doseLogs.all.single().status)
        assertTrue(vm.uiState.value.dueSoon.isEmpty())
        assertEquals(1, vm.uiState.value.completedCount)
        assertEquals("follow-up reminders are cancelled", 1, scheduler.cancelledFollowUps.size)
    }
}
