package com.ip.dosecue.core.data.export

import com.ip.dosecue.core.common.AppInfo
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.model.Medication
import com.ip.dosecue.core.testing.FakeTimeProvider
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Test

class DataExporterTest {

    private val exporter = DataExporter(
        appInfo = AppInfo(versionName = "9.9.9"),
        time = FakeTimeProvider(start = LocalDateTime.of(2026, 3, 10, 12, 0)),
    )

    private val medication = Medication(
        id = 10,
        name = "Ibuprofen",
        dosage = "200 mg",
        frequency = Frequency.WEEKLY,
        times = listOf(LocalTime.of(8, 0), LocalTime.of(20, 0)),
        daysOfWeek = setOf(DayOfWeek.FRIDAY, DayOfWeek.MONDAY),
        startDate = LocalDate.of(2026, 1, 1),
        endDate = null,
        notes = "With food",
    )

    private fun log(status: DoseStatus, actionTimestamp: Long?) = DoseLog(
        id = 1,
        medicationId = 10,
        scheduledDate = LocalDate.of(2026, 2, 13),
        scheduledTime = LocalTime.of(8, 0),
        status = status,
        actionTimestamp = actionTimestamp,
    )

    private fun export(medications: List<Medication> = emptyList(), logs: List<DoseLog> = emptyList()): JsonObject =
        Json.parseToJsonElement(exporter.exportToJson(medications, logs)).jsonObject

    @Test
    fun `header carries format version, real app version and export time`() {
        // Regression: appVersion was hardcoded to "1.0" regardless of the build.
        val root = export()
        assertEquals(DataExporter.FORMAT_VERSION, root.getValue("formatVersion").jsonPrimitive.content.toInt())
        assertEquals("9.9.9", root.getValue("appVersion").jsonPrimitive.content)
        assertEquals("2026-03-10T12:00Z", root.getValue("exportedAt").jsonPrimitive.content)
    }

    @Test
    fun `empty data produces empty arrays`() {
        val root = export()
        assertEquals(0, root.getValue("medications").jsonArray.size)
        assertEquals(0, root.getValue("doseLogs").jsonArray.size)
    }

    @Test
    fun `medications are exported so dose logs are meaningful on their own`() {
        val med = export(medications = listOf(medication)).getValue("medications").jsonArray.single().jsonObject
        assertEquals("Ibuprofen", med.getValue("name").jsonPrimitive.content)
        assertEquals(listOf("08:00", "20:00"), med.getValue("times").jsonArray.map { it.jsonPrimitive.content })
        assertEquals(listOf("MONDAY", "FRIDAY"), med.getValue("daysOfWeek").jsonArray.map { it.jsonPrimitive.content })
        assertEquals(JsonNull, med.getValue("endDate"))
    }

    @Test
    fun `dose log fields are exported`() {
        val entry = export(logs = listOf(log(DoseStatus.TAKEN, 1739440800000))).getValue("doseLogs").jsonArray.single().jsonObject
        assertEquals(10L, entry.getValue("medicationId").jsonPrimitive.long)
        assertEquals("2026-02-13", entry.getValue("scheduledDate").jsonPrimitive.content)
        assertEquals("08:00", entry.getValue("scheduledTime").jsonPrimitive.content)
        assertEquals("TAKEN", entry.getValue("status").jsonPrimitive.content)
        assertEquals(1739440800000, entry.getValue("actionTimestamp").jsonPrimitive.long)
    }

    @Test
    fun `missing action timestamp is exported as null`() {
        val entry = export(logs = listOf(log(DoseStatus.PENDING, null))).getValue("doseLogs").jsonArray.single().jsonObject
        assertEquals(JsonNull, entry.getValue("actionTimestamp"))
    }
}
