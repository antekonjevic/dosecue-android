package com.ip.dosecue.core.database

import androidx.room.TypeConverter
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class Converters {

    // --- LocalTime List ---

    @TypeConverter
    fun fromLocalTimeList(times: List<LocalTime>): String = times.joinToString(",") { it.toString() }

    @TypeConverter
    fun toLocalTimeList(value: String): List<LocalTime> {
        if (value.isEmpty()) return emptyList()
        return value.split(",").map { LocalTime.parse(it) }
    }

    // --- LocalDate ---

    @TypeConverter
    fun fromLocalDate(date: LocalDate): String = date.toString()

    @TypeConverter
    fun toLocalDate(value: String): LocalDate = LocalDate.parse(value)

    // --- Nullable LocalDate ---

    @TypeConverter
    fun fromLocalDateNullable(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun toLocalDateNullable(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    // --- LocalTime ---

    @TypeConverter
    fun fromLocalTime(time: LocalTime): String = time.toString()

    @TypeConverter
    fun toLocalTime(value: String): LocalTime = LocalTime.parse(value)

    // --- DayOfWeek Set ---

    @TypeConverter
    fun fromDayOfWeekSet(days: Set<DayOfWeek>): String = days.joinToString(",") { it.name }

    @TypeConverter
    fun toDayOfWeekSet(value: String): Set<DayOfWeek> {
        if (value.isEmpty()) return emptySet()
        return value.split(",").map { DayOfWeek.valueOf(it) }.toSet()
    }

    // --- Frequency Enum ---

    @TypeConverter
    fun fromFrequency(frequency: Frequency): String = frequency.name

    @TypeConverter
    fun toFrequency(value: String): Frequency = Frequency.valueOf(value)

    // --- DoseStatus Enum ---

    @TypeConverter
    fun fromDoseStatus(status: DoseStatus): String = status.name

    @TypeConverter
    fun toDoseStatus(value: String): DoseStatus = DoseStatus.valueOf(value)
}
