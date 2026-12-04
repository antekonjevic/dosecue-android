package com.ip.dosecue.core.domain.schedule

import com.ip.dosecue.core.model.UserPreferences
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DndHelperTest {

    private fun prefs(startHour: Int = 22, startMinute: Int = 0, endHour: Int = 7, endMinute: Int = 0) = UserPreferences(
        dndStartHour = startHour,
        dndStartMinute = startMinute,
        dndEndHour = endHour,
        dndEndMinute = endMinute,
    )

    // --- Overnight DND window (22:00 - 07:00) ---

    @Test
    fun `time at 23_00 is in overnight DND`() {
        assertTrue(DndHelper.isInDndWindow(LocalTime.of(23, 0), prefs()))
    }

    @Test
    fun `time at 03_00 is in overnight DND`() {
        assertTrue(DndHelper.isInDndWindow(LocalTime.of(3, 0), prefs()))
    }

    @Test
    fun `time at 07_00 is not in overnight DND (end is exclusive)`() {
        assertFalse(DndHelper.isInDndWindow(LocalTime.of(7, 0), prefs()))
    }

    @Test
    fun `time at 22_00 is in overnight DND (start is inclusive)`() {
        assertTrue(DndHelper.isInDndWindow(LocalTime.of(22, 0), prefs()))
    }

    @Test
    fun `time at 12_00 is not in overnight DND`() {
        assertFalse(DndHelper.isInDndWindow(LocalTime.of(12, 0), prefs()))
    }

    @Test
    fun `time at 21_59 is not in overnight DND`() {
        assertFalse(DndHelper.isInDndWindow(LocalTime.of(21, 59), prefs()))
    }

    // --- Same-day DND window (13:00 - 15:00) ---

    @Test
    fun `time at 14_00 is in same-day DND`() {
        assertTrue(
            DndHelper.isInDndWindow(
                LocalTime.of(14, 0),
                prefs(startHour = 13, startMinute = 0, endHour = 15, endMinute = 0),
            ),
        )
    }

    @Test
    fun `time at 12_00 is not in same-day DND`() {
        assertFalse(
            DndHelper.isInDndWindow(
                LocalTime.of(12, 0),
                prefs(startHour = 13, startMinute = 0, endHour = 15, endMinute = 0),
            ),
        )
    }

    @Test
    fun `time at 15_00 is not in same-day DND (end is exclusive)`() {
        assertFalse(
            DndHelper.isInDndWindow(
                LocalTime.of(15, 0),
                prefs(startHour = 13, startMinute = 0, endHour = 15, endMinute = 0),
            ),
        )
    }

    @Test
    fun `time at 13_00 is in same-day DND (start is inclusive)`() {
        assertTrue(
            DndHelper.isInDndWindow(
                LocalTime.of(13, 0),
                prefs(startHour = 13, startMinute = 0, endHour = 15, endMinute = 0),
            ),
        )
    }

    // --- windowEnd: where deferred reminders go ---

    @Test
    fun `window end is later today when still before the end time`() {
        val now = LocalDateTime.of(2026, 3, 10, 3, 0)
        assertEquals(LocalDateTime.of(2026, 3, 10, 7, 0), DndHelper.windowEnd(now, prefs()))
    }

    @Test
    fun `window end is tomorrow when the overnight window has just started`() {
        val now = LocalDateTime.of(2026, 3, 10, 22, 30)
        assertEquals(LocalDateTime.of(2026, 3, 11, 7, 0), DndHelper.windowEnd(now, prefs()))
    }
}
