package com.ip.dosecue.core.database

import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ConvertersTest {

    private lateinit var converters: Converters

    @Before
    fun setUp() {
        converters = Converters()
    }

    // --- LocalTime List ---

    @Test
    fun fromLocalTimeList_singleTime_returnsCorrectString() {
        val times = listOf(LocalTime.of(8, 0))
        assertEquals("08:00", converters.fromLocalTimeList(times))
    }

    @Test
    fun fromLocalTimeList_multipleTimes_returnsCommaSeparated() {
        val times = listOf(LocalTime.of(8, 0), LocalTime.of(18, 0))
        assertEquals("08:00,18:00", converters.fromLocalTimeList(times))
    }

    @Test
    fun toLocalTimeList_validString_returnsCorrectList() {
        val result = converters.toLocalTimeList("08:00,18:00")
        assertEquals(listOf(LocalTime.of(8, 0), LocalTime.of(18, 0)), result)
    }

    @Test
    fun toLocalTimeList_emptyString_returnsEmptyList() {
        val result = converters.toLocalTimeList("")
        assertTrue(result.isEmpty())
    }

    @Test
    fun localTimeList_roundTrip() {
        val original = listOf(LocalTime.of(8, 30), LocalTime.of(14, 0), LocalTime.of(20, 15))
        val serialized = converters.fromLocalTimeList(original)
        val deserialized = converters.toLocalTimeList(serialized)
        assertEquals(original, deserialized)
    }

    // --- LocalDate ---

    @Test
    fun localDate_roundTrip() {
        val original = LocalDate.of(2026, 2, 13)
        val serialized = converters.fromLocalDate(original)
        val deserialized = converters.toLocalDate(serialized)
        assertEquals(original, deserialized)
    }

    // --- Nullable LocalDate ---

    @Test
    fun localDateNullable_withValue_roundTrip() {
        val original = LocalDate.of(2026, 6, 15)
        val serialized = converters.fromLocalDateNullable(original)
        val deserialized = converters.toLocalDateNullable(serialized)
        assertEquals(original, deserialized)
    }

    @Test
    fun localDateNullable_withNull_returnsNull() {
        assertNull(converters.fromLocalDateNullable(null))
        assertNull(converters.toLocalDateNullable(null))
    }

    // --- LocalTime ---

    @Test
    fun localTime_roundTrip() {
        val original = LocalTime.of(14, 30)
        val serialized = converters.fromLocalTime(original)
        val deserialized = converters.toLocalTime(serialized)
        assertEquals(original, deserialized)
    }

    // --- DayOfWeek Set ---

    @Test
    fun fromDayOfWeekSet_multipleDays_returnsCommaSeparated() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val result = converters.fromDayOfWeekSet(days)
        val resultDays = result.split(",").map { DayOfWeek.valueOf(it) }.toSet()
        assertEquals(days, resultDays)
    }

    @Test
    fun toDayOfWeekSet_emptyString_returnsEmptySet() {
        val result = converters.toDayOfWeekSet("")
        assertTrue(result.isEmpty())
    }

    @Test
    fun dayOfWeekSet_roundTrip() {
        val original = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)
        val serialized = converters.fromDayOfWeekSet(original)
        val deserialized = converters.toDayOfWeekSet(serialized)
        assertEquals(original, deserialized)
    }

    // --- Frequency Enum ---

    @Test
    fun frequency_roundTrip_allValues() {
        for (frequency in Frequency.entries) {
            val serialized = converters.fromFrequency(frequency)
            val deserialized = converters.toFrequency(serialized)
            assertEquals(frequency, deserialized)
        }
    }

    // --- DoseStatus Enum ---

    @Test
    fun doseStatus_roundTrip_allValues() {
        for (status in DoseStatus.entries) {
            val serialized = converters.fromDoseStatus(status)
            val deserialized = converters.toDoseStatus(serialized)
            assertEquals(status, deserialized)
        }
    }
}
