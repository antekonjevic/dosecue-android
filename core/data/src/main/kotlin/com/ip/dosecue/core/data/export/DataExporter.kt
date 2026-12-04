package com.ip.dosecue.core.data.export

import com.ip.dosecue.core.common.AppInfo
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.common.time.nowZoned
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.Medication
import javax.inject.Inject
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Produces the user's data export: every medication plus the full dose history.
 *
 * Uses kotlinx.serialization rather than `org.json`: `org.json` ships inside the Android framework,
 * so in plain JVM unit tests every call throws "Method ... not mocked" (which is why the old tests
 * all failed). kotlinx.serialization is a regular library and behaves the same everywhere.
 */
class DataExporter @Inject constructor(private val appInfo: AppInfo, private val time: TimeProvider) {
    private val json = Json { prettyPrint = true }

    fun exportToJson(medications: List<Medication>, doseLogs: List<DoseLog>): String {
        val root = buildJsonObject {
            put("formatVersion", FORMAT_VERSION)
            put("appVersion", appInfo.versionName)
            put("exportedAt", time.nowZoned().toOffsetDateTime().toString())
            putJsonArray("medications") {
                medications.forEach { med ->
                    add(
                        buildJsonObject {
                            put("id", med.id)
                            put("name", med.name)
                            put("dosage", med.dosage)
                            put("frequency", med.frequency.name)
                            putJsonArray("times") { med.times.forEach { add(it.toString()) } }
                            putJsonArray("daysOfWeek") { med.daysOfWeek.sorted().forEach { add(it.name) } }
                            put("startDate", med.startDate.toString())
                            put("endDate", med.endDate?.toString().toJson())
                            put("notes", med.notes)
                            put("isActive", med.isActive)
                        },
                    )
                }
            }
            putJsonArray("doseLogs") {
                doseLogs.forEach { log ->
                    add(
                        buildJsonObject {
                            put("medicationId", log.medicationId)
                            put("scheduledDate", log.scheduledDate.toString())
                            put("scheduledTime", log.scheduledTime.toString())
                            put("status", log.status.name)
                            put("actionTimestamp", log.actionTimestamp?.let(::JsonPrimitive) ?: JsonNull)
                        },
                    )
                }
            }
        }
        return json.encodeToString(JsonElement.serializer(), root)
    }

    private fun String?.toJson(): JsonElement = this?.let(::JsonPrimitive) ?: JsonNull

    companion object {
        /** Bump when the export's structure changes, so importers can tell versions apart. */
        const val FORMAT_VERSION = 1
    }
}
