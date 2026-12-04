package com.ip.dosecue.core.domain.schedule

import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DoseScheduleCalculatorTest {

    private fun createMedication(
        frequency: Frequency = Frequency.DAILY,
        times: List<LocalTime> = listOf(LocalTime.of(8, 0)),
        daysOfWeek: Set<DayOfWeek> = emptySet(),
        startDate: LocalDate = LocalDate.of(2026, 1, 1),
        endDate: LocalDate? = null,
    ) = Medication(
        id = 1,
        name = "Test Med",
        dosage = "1 tablet",
        frequency = frequency,
        times = times,
        daysOfWeek = daysOfWeek,
        startDate = startDate,
        endDate = endDate,
        notes = "",
    )

    // --- isDateApplicable ---

    @Test
    fun `daily frequency is applicable every day`() {
        val med = createMedication(frequency = Frequency.DAILY)
        val date = LocalDate.of(2026, 2, 10)
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, date))
    }

    @Test
    fun `daily frequency is not applicable before start date`() {
        val med = createMedication(
            frequency = Frequency.DAILY,
            startDate = LocalDate.of(2026, 3, 1),
        )
        val date = LocalDate.of(2026, 2, 28)
        assertFalse(DoseScheduleCalculator.isDateApplicable(med, date))
    }

    @Test
    fun `every other day from start date`() {
        val startDate = LocalDate.of(2026, 2, 1)
        val med = createMedication(
            frequency = Frequency.EVERY_OTHER_DAY,
            startDate = startDate,
        )
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, startDate))
        assertFalse(DoseScheduleCalculator.isDateApplicable(med, startDate.plusDays(1)))
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, startDate.plusDays(2)))
        assertFalse(DoseScheduleCalculator.isDateApplicable(med, startDate.plusDays(3)))
    }

    @Test
    fun `weekly frequency only on specified days`() {
        val med = createMedication(
            frequency = Frequency.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
        )
        val monday = LocalDate.of(2026, 2, 2) // Monday
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, monday))
        assertFalse(DoseScheduleCalculator.isDateApplicable(med, monday.plusDays(1)))
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, monday.plusDays(4)))
    }

    @Test
    fun `custom frequency with specific days`() {
        val med = createMedication(
            frequency = Frequency.CUSTOM,
            daysOfWeek = setOf(DayOfWeek.WEDNESDAY),
        )
        val wednesday = LocalDate.of(2026, 2, 4) // Wednesday
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, wednesday))
        assertFalse(DoseScheduleCalculator.isDateApplicable(med, wednesday.plusDays(1)))
    }

    @Test
    fun `custom frequency with empty days is applicable every day`() {
        val med = createMedication(
            frequency = Frequency.CUSTOM,
            daysOfWeek = emptySet(),
        )
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, LocalDate.of(2026, 2, 10)))
    }

    @Test
    fun `twice daily is applicable every day`() {
        val med = createMedication(frequency = Frequency.TWICE_DAILY)
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, LocalDate.of(2026, 2, 10)))
    }

    // --- getDoseTimesForDate ---

    @Test
    fun `getDoseTimesForDate returns times for applicable date`() {
        val times = listOf(LocalTime.of(8, 0), LocalTime.of(18, 0))
        val med = createMedication(
            frequency = Frequency.TWICE_DAILY,
            times = times,
        )
        val result = DoseScheduleCalculator.getDoseTimesForDate(med, LocalDate.of(2026, 2, 10))
        assertEquals(times, result)
    }

    @Test
    fun `getDoseTimesForDate returns empty for non-applicable date`() {
        val med = createMedication(
            frequency = Frequency.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.MONDAY),
        )
        val tuesday = LocalDate.of(2026, 2, 3) // Tuesday
        val result = DoseScheduleCalculator.getDoseTimesForDate(med, tuesday)
        assertEquals(emptyList<LocalTime>(), result)
    }

    @Test
    fun `getDoseTimesForDate returns empty after end date`() {
        val med = createMedication(
            endDate = LocalDate.of(2026, 2, 15),
        )
        val result = DoseScheduleCalculator.getDoseTimesForDate(med, LocalDate.of(2026, 2, 16))
        assertEquals(emptyList<LocalTime>(), result)
    }

    @Test
    fun `getDoseTimesForDate returns times on end date itself`() {
        val times = listOf(LocalTime.of(8, 0))
        val med = createMedication(
            times = times,
            endDate = LocalDate.of(2026, 2, 15),
        )
        val result = DoseScheduleCalculator.getDoseTimesForDate(med, LocalDate.of(2026, 2, 15))
        assertEquals(times, result)
    }

    // --- nextOccurrence ---

    @Test
    fun `nextOccurrence returns today's slot when it is still ahead`() {
        val med = createMedication()
        val next = DoseScheduleCalculator.nextOccurrence(
            med,
            LocalTime.of(8, 0),
            after = LocalDateTime.of(2026, 2, 10, 7, 0),
        )
        assertEquals(LocalDateTime.of(2026, 2, 10, 8, 0), next)
    }

    @Test
    fun `nextOccurrence is strictly after the reference so a fired dose yields the following one`() {
        // Regression: the first reminder fires 5 min *before* the dose. Re-scheduling relative to
        // "now" returned the same dose again; relative to the dose itself it must be tomorrow.
        val med = createMedication()
        val dose = LocalDateTime.of(2026, 2, 10, 8, 0)
        assertEquals(dose.plusDays(1), DoseScheduleCalculator.nextOccurrence(med, LocalTime.of(8, 0), after = dose))
    }

    @Test
    fun `nextOccurrence skips non-applicable days`() {
        val med = createMedication(
            frequency = Frequency.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.MONDAY),
        )
        // 2026-02-10 is a Tuesday -> next Monday is 2026-02-16.
        val next = DoseScheduleCalculator.nextOccurrence(
            med,
            LocalTime.of(8, 0),
            after = LocalDateTime.of(2026, 2, 10, 9, 0),
        )
        assertEquals(LocalDateTime.of(2026, 2, 16, 8, 0), next)
    }

    @Test
    fun `nextOccurrence returns null once the medication has ended`() {
        val med = createMedication(endDate = LocalDate.of(2026, 2, 10))
        val next = DoseScheduleCalculator.nextOccurrence(
            med,
            LocalTime.of(8, 0),
            after = LocalDateTime.of(2026, 2, 10, 8, 0),
        )
        assertNull(next)
    }
}
