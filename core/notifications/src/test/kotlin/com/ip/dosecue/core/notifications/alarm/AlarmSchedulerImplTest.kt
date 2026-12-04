package com.ip.dosecue.core.notifications.alarm

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.model.ScheduledDose
import com.ip.dosecue.core.testing.FakeTimeProvider
import com.ip.dosecue.core.testing.repository.FakeMedicationRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowPendingIntent

/**
 * The real AlarmManager adapter, against Robolectric's simulated AlarmManager: what is actually
 * handed to the OS (trigger time, exactness, identity), which the domain tests can't see.
 */
@RunWith(AndroidJUnit4::class)
class AlarmSchedulerImplTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val alarms: ShadowAlarmManager = shadowOf(context.getSystemService(AlarmManager::class.java))
    private val time = FakeTimeProvider(start = LocalDateTime.of(2026, 3, 10, 7, 0))

    private val medication = Medication(
        id = 1,
        name = "Ibuprofen",
        dosage = "200 mg",
        frequency = Frequency.DAILY,
        times = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)),
        daysOfWeek = emptySet(),
        startDate = LocalDate.of(2026, 1, 1),
        endDate = null,
        notes = "",
    )
    private val scheduler = AlarmSchedulerImpl(context, FakeMedicationRepository(medication), time)

    private fun at(hour: Int, minute: Int) = LocalDateTime.of(2026, 3, 10, hour, minute).toInstant(ZoneOffset.UTC).toEpochMilli()

    // Robolectric 4.18 deprecated the `operation` field but offers no getter to replace it yet.
    @Suppress("DEPRECATION")
    private fun ShadowAlarmManager.ScheduledAlarm.intent() = (shadowOf(operation) as ShadowPendingIntent).savedIntent

    @Before
    fun grantExactAlarms() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun `schedules an exact, idle-proof alarm at each upcoming dose time`() {
        scheduler.scheduleUpcoming(medication)

        val scheduled = alarms.scheduledAlarms.sortedBy { it.triggerAtMs }
        assertEquals(listOf(at(8, 0), at(20, 0)), scheduled.map { it.triggerAtMs })
        scheduled.forEach {
            assertEquals(AlarmManager.RTC_WAKEUP, it.getType())
            assertTrue("must fire in Doze", it.isAllowWhileIdle)
            assertEquals("exact", 0L, it.windowLengthMs)
        }
        val intent = scheduled.first().intent()
        assertEquals(DoseAlarmReceiver::class.java.name, intent.component?.className)
        assertEquals(ReminderIntents.alarmKey(1, LocalTime.of(8, 0), ReminderStage.INITIAL), intent.dataString)
        assertEquals("2026-03-10T08:00", intent.getStringExtra(ReminderIntents.EXTRA_DOSE_DATE_TIME))
    }

    @Test
    fun `without exact-alarm access it still schedules, inexactly`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        scheduler.scheduleUpcoming(medication)

        assertEquals(2, alarms.scheduledAlarms.size)
        alarms.scheduledAlarms.forEach { assertNotEquals("inexact", 0L, it.windowLengthMs) }
    }

    @Test
    fun `rescheduling the same slot and stage replaces the alarm instead of adding one`() {
        scheduler.scheduleUpcoming(medication)
        scheduler.scheduleUpcoming(medication)
        assertEquals(2, alarms.scheduledAlarms.size)
    }

    @Test
    fun `a dose that is already due fires immediately rather than being skipped`() {
        val dose = ScheduledDose(1, LocalDateTime.of(2026, 3, 10, 6, 0))
        scheduler.schedule(dose, ReminderStage.RETRY, at = dose.dateTime.toInstant(ZoneOffset.UTC))
        assertEquals(at(7, 0), alarms.scheduledAlarms.single().triggerAtMs)
    }

    @Test
    fun `follow-up stages are separate alarms and cancelFollowUps removes only them`() {
        val dose = ScheduledDose(1, LocalDateTime.of(2026, 3, 10, 8, 0))
        scheduler.scheduleUpcoming(medication)
        scheduler.schedule(dose, ReminderStage.FOLLOW_UP, at = time.now())
        scheduler.schedule(dose, ReminderStage.RETRY, at = time.now())
        assertEquals(4, alarms.scheduledAlarms.size)

        scheduler.cancelFollowUps(dose)

        assertEquals(listOf(at(8, 0), at(20, 0)), alarms.scheduledAlarms.map { it.triggerAtMs }.sorted())
    }

    @Test
    fun `cancelAll removes every stage for the given slots`() {
        val dose = ScheduledDose(1, LocalDateTime.of(2026, 3, 10, 8, 0))
        scheduler.scheduleUpcoming(medication)
        scheduler.schedule(dose, ReminderStage.FINAL, at = time.now())

        scheduler.cancelAll(1, medication.times)

        assertTrue(alarms.scheduledAlarms.isEmpty())
    }

    @Test
    fun `ensureAllScheduled only fills in missing slots`() = runTest {
        scheduler.scheduleUpcoming(medication, LocalTime.of(8, 0), after = time.nowLocalDateTime())
        val existing = alarms.scheduledAlarms.single()

        scheduler.ensureAllScheduled()

        assertEquals(2, alarms.scheduledAlarms.size)
        assertTrue("the existing alarm was left alone", existing in alarms.scheduledAlarms)
    }

    private fun FakeTimeProvider.nowLocalDateTime() = LocalDateTime.ofInstant(now(), zone())
}
