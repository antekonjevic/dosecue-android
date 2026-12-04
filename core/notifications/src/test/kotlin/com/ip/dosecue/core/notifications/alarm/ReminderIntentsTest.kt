package com.ip.dosecue.core.notifications.alarm

import com.ip.dosecue.core.domain.reminder.ReminderStage
import com.ip.dosecue.core.model.ScheduledDose
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderIntentsTest {

    @Test
    fun `every medication, slot and stage gets its own alarm identity`() {
        // Regression: follow-ups and snoozes were all keyed to time slot 0, so for a medication
        // taken several times a day they overwrote each other and the next day's reminder.
        val keys = buildList {
            for (medicationId in listOf(1L, 2L, 1000L)) {
                for (slot in listOf(LocalTime.of(8, 0), LocalTime.of(12, 0), LocalTime.of(20, 0))) {
                    for (stage in ReminderStage.entries) add(ReminderIntents.alarmKey(medicationId, slot, stage))
                }
            }
        }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun `parseAlarm round-trips what the scheduler writes`() {
        val dose = ScheduledDose(42, LocalDateTime.of(2026, 3, 10, 8, 0))
        val parsed = ReminderIntents.parseAlarm(42, dose.dateTime.toString(), ReminderStage.FOLLOW_UP.name)
        assertEquals(dose to ReminderStage.FOLLOW_UP, parsed)
    }

    @Test
    fun `parseAlarm rejects malformed extras instead of crashing`() {
        assertNull(ReminderIntents.parseAlarm(-1, "2026-03-10T08:00", "INITIAL"))
        assertNull(ReminderIntents.parseAlarm(1, null, "INITIAL"))
        assertNull(ReminderIntents.parseAlarm(1, "not-a-date", "INITIAL"))
        assertNull(ReminderIntents.parseAlarm(1, "2026-03-10T08:00", "BOGUS"))
    }
}
