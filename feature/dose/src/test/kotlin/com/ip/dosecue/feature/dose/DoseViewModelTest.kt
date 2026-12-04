package com.ip.dosecue.feature.dose

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.core.domain.DoseActions
import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.testing.FakeAlarmScheduler
import com.ip.dosecue.core.testing.FakeReminderNotifier
import com.ip.dosecue.core.testing.FakeTimeProvider
import com.ip.dosecue.core.testing.MainDispatcherRule
import com.ip.dosecue.core.testing.repository.FakeDoseLogRepository
import com.ip.dosecue.core.testing.repository.FakeMedicationRepository
import com.ip.dosecue.core.testing.repository.FakeUserPreferencesRepository
import com.ip.dosecue.feature.dose.navigation.DoseRoute
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Robolectric only because `SavedStateHandle(route = ...)` stores the arguments in a real Bundle. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DoseViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val time = FakeTimeProvider(start = LocalDateTime.of(2026, 3, 10, 8, 2))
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
    private val doseLogs = FakeDoseLogRepository(clock = time::now)
    private val scheduler = FakeAlarmScheduler()

    /** The SavedStateHandle is built from the route, exactly as navigation fills it. */
    private fun viewModel(medicationId: Long = 1) = DoseViewModel(
        medicationRepository = FakeMedicationRepository(medication),
        doseLogRepository = doseLogs,
        doseActions = DoseActions(doseLogs, FakeUserPreferencesRepository(), scheduler, FakeReminderNotifier(), time),
        time = time,
        savedStateHandle = SavedStateHandle(
            route = DoseRoute(
                medicationId = medicationId,
                scheduledTimeEpoch = LocalDateTime.of(2026, 3, 10, 8, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
            ),
        ),
    )

    @Test
    fun `loads the medication and the dose time from the route`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(medication, state.medication)
        assertEquals(LocalTime.of(8, 0), state.scheduledTime)
        assertEquals("opening the screen creates the dose's log", 1, state.todayTotalCount)
    }

    @Test
    fun `unknown medication shows not-found instead of crashing`() = runTest {
        val vm = viewModel(medicationId = 99)
        advanceUntilIdle()
        assertNull(vm.uiState.value.medication)
        assertEquals(false, vm.uiState.value.isLoading)
    }

    @Test
    fun `taken records the dose and completes the screen`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onTaken()
        advanceUntilIdle()

        assertEquals(DoseStatus.TAKEN, doseLogs.all.single().status)
        assertEquals(DoseAction.TAKEN, vm.uiState.value.completedAction)
    }

    @Test
    fun `snooze schedules a retry`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onSnoozed()
        advanceUntilIdle()

        assertEquals(ReminderStage.RETRY, scheduler.oneOffs.single().stage)
        assertEquals(DoseAction.SNOOZED, vm.uiState.value.completedAction)
    }

    @Test
    fun `a second tap after acting is ignored`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onSkipped()
        advanceUntilIdle()
        vm.onTaken()
        advanceUntilIdle()

        assertEquals(DoseStatus.SKIPPED, doseLogs.all.single().status)
        assertEquals(DoseAction.SKIPPED, vm.uiState.value.completedAction)
    }
}
