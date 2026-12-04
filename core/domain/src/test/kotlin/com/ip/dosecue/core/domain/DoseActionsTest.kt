package com.ip.dosecue.core.domain

import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.ScheduledDose
import com.ip.dosecue.core.model.UserPreferences
import com.ip.dosecue.core.testing.FakeAlarmScheduler
import com.ip.dosecue.core.testing.FakeReminderNotifier
import com.ip.dosecue.core.testing.FakeTimeProvider
import com.ip.dosecue.core.testing.repository.FakeDoseLogRepository
import com.ip.dosecue.core.testing.repository.FakeUserPreferencesRepository
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DoseActionsTest {

    private val now = LocalDateTime.of(2026, 3, 10, 8, 2)
    private val dose = ScheduledDose(medicationId = 1, dateTime = LocalDateTime.of(2026, 3, 10, 8, 0))

    private val time = FakeTimeProvider(start = now)
    private val doseLogs = FakeDoseLogRepository(clock = time::now)
    private val scheduler = FakeAlarmScheduler()
    private val notifier = FakeReminderNotifier()

    private val actions = DoseActions(
        doseLogRepository = doseLogs,
        userPreferencesRepository = FakeUserPreferencesRepository(UserPreferences(snoozeDurationMinutes = 15)),
        alarmScheduler = scheduler,
        notifier = notifier,
        time = time,
    )

    @Test
    fun `taking a dose with no log yet creates one and settles it`() = runTest {
        // Regression: the dashboard path force-unwrapped (!!) a freshly inserted log.
        actions.markTaken(dose)

        val log = doseLogs.all.single()
        assertEquals(DoseStatus.TAKEN, log.status)
        assertEquals(now.toInstant(ZoneOffset.UTC).toEpochMilli(), log.actionTimestamp)
        assertEquals(listOf(dose), scheduler.cancelledFollowUps)
        assertEquals(listOf(dose), notifier.cancelled)
    }

    @Test
    fun `skipping reuses the existing log`() = runTest {
        doseLogs.getOrCreatePending(dose)

        actions.skip(dose)

        assertEquals(DoseStatus.SKIPPED, doseLogs.all.single().status)
    }

    @Test
    fun `snooze cancels pending follow-ups and re-reminds after the snooze duration`() = runTest {
        // Regression: snoozing left the FOLLOW_UP alarm in place, so it rang during the snooze.
        actions.snooze(dose)

        assertEquals(DoseStatus.SNOOZED, doseLogs.all.single().status)
        assertEquals(listOf(dose), scheduler.cancelledFollowUps)
        val retry = scheduler.oneOffs.single()
        assertEquals(ReminderStage.RETRY, retry.stage)
        assertEquals(now.toInstant(ZoneOffset.UTC).plus(Duration.ofMinutes(15)), retry.at)
        assertTrue("snooze never schedules ahead", scheduler.upcoming.isEmpty())
    }
}
