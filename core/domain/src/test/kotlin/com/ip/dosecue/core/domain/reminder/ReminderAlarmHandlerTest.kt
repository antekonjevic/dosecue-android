package com.ip.dosecue.core.domain.reminder

import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import com.ip.dosecue.core.model.UserPreferences
import com.ip.dosecue.core.testing.FakeAlarmScheduler
import com.ip.dosecue.core.testing.FakeReminderNotifier
import com.ip.dosecue.core.testing.FakeTimeProvider
import com.ip.dosecue.core.testing.repository.FakeDoseLogRepository
import com.ip.dosecue.core.testing.repository.FakeMedicationRepository
import com.ip.dosecue.core.testing.repository.FakeUserPreferencesRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderAlarmHandlerTest {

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
    private val dose = ScheduledDose(medicationId = 1, dateTime = LocalDateTime.of(2026, 3, 10, 8, 0))

    // The INITIAL reminder fires at the 08:00 dose time.
    private val time = FakeTimeProvider(start = LocalDateTime.of(2026, 3, 10, 8, 0))
    private val medications = FakeMedicationRepository(medication)
    private val doseLogs = FakeDoseLogRepository(clock = time::now)
    private val scheduler = FakeAlarmScheduler()
    private val notifier = FakeReminderNotifier()
    private val preferences = FakeUserPreferencesRepository(
        UserPreferences(dndStartHour = 22, dndStartMinute = 0, dndEndHour = 7, dndEndMinute = 0),
    )

    private val handler = ReminderAlarmHandler(
        medicationRepository = medications,
        doseLogRepository = doseLogs,
        userPreferencesRepository = preferences,
        alarmScheduler = scheduler,
        notifier = notifier,
        time = time,
    )

    private fun at(hour: Int, minute: Int) = LocalDateTime.of(2026, 3, 10, hour, minute).toInstant(ZoneOffset.UTC)

    @Test
    fun `initial reminder schedules the next occurrence after this dose`() = runTest {
        // Regression: the next day's alarm was never scheduled, so reminders stopped after one day.
        handler.onAlarm(dose, ReminderStage.INITIAL)

        val next = scheduler.upcoming.single()
        assertEquals(LocalTime.of(8, 0), next.slot)
        assertEquals("must be relative to the dose, not to 'now'", dose.dateTime, next.after)
    }

    @Test
    fun `initial reminder notifies, logs a pending dose and schedules the follow-up`() = runTest {
        handler.onAlarm(dose, ReminderStage.INITIAL)

        assertEquals(listOf(dose), notifier.reminders)
        assertEquals(DoseStatus.PENDING, doseLogs.all.single().status)
        val followUp = scheduler.oneOffs.single()
        assertEquals(ReminderStage.FOLLOW_UP, followUp.stage)
        assertEquals(at(8, 0).plus(ReminderTiming.FOLLOW_UP_DELAY), followUp.at)
    }

    @Test
    fun `follow-up schedules the final stage`() = runTest {
        time.setNow(LocalDateTime.of(2026, 3, 10, 8, 10))
        handler.onAlarm(dose, ReminderStage.FOLLOW_UP)

        val final = scheduler.oneOffs.single()
        assertEquals(ReminderStage.FINAL, final.stage)
        assertEquals(at(8, 10).plus(ReminderTiming.FINAL_DELAY), final.at)
        assertTrue("only INITIAL schedules ahead", scheduler.upcoming.isEmpty())
    }

    @Test
    fun `final stage marks the dose missed with a silent notice`() = runTest {
        handler.onAlarm(dose, ReminderStage.FINAL)

        assertEquals(DoseStatus.MISSED, doseLogs.all.single().status)
        assertEquals(listOf(dose), notifier.missed)
        assertTrue(notifier.reminders.isEmpty())
        assertTrue(scheduler.oneOffs.isEmpty())
    }

    @Test
    fun `reminder during quiet hours is deferred to the end of quiet hours, not dropped`() = runTest {
        // Regression: alarms inside the DND window used to return early and the dose was lost.
        val lateDose = ScheduledDose(1, LocalDateTime.of(2026, 3, 10, 23, 0))
        time.setNow(LocalDateTime.of(2026, 3, 10, 23, 0))

        handler.onAlarm(lateDose, ReminderStage.INITIAL)

        assertTrue(notifier.reminders.isEmpty())
        val retry = scheduler.oneOffs.single()
        assertEquals(ReminderStage.RETRY, retry.stage)
        assertEquals(LocalDateTime.of(2026, 3, 11, 7, 0).toInstant(ZoneOffset.UTC), retry.at)
        assertEquals("the chain still continues", 1, scheduler.upcoming.size)
    }

    @Test
    fun `already taken dose is not reminded but the chain continues`() = runTest {
        doseLogs.updateStatus(doseLogs.getOrCreatePending(dose).id, DoseStatus.TAKEN)

        handler.onAlarm(dose, ReminderStage.INITIAL)

        assertTrue(notifier.reminders.isEmpty())
        assertTrue(scheduler.oneOffs.isEmpty())
        assertEquals(1, scheduler.upcoming.size)
    }

    @Test
    fun `alarm for a deleted or inactive medication does nothing`() = runTest {
        medications.update(medication.copy(isActive = false))

        handler.onAlarm(dose, ReminderStage.INITIAL)
        handler.onAlarm(ScheduledDose(medicationId = 999, dateTime = dose.dateTime), ReminderStage.INITIAL)

        assertTrue(notifier.reminders.isEmpty())
        assertTrue(scheduler.upcoming.isEmpty())
        assertTrue(doseLogs.all.isEmpty())
    }
}
