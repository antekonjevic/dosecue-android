# Phase 8: Testing

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Implement comprehensive unit tests, integration tests, and UI tests across all layers of the application, plus provide a manual QA script for scenarios that cannot be automated.

**Prerequisites:** Phase 0-7 complete (all features implemented and polished).

**Deliverables:**
- Unit tests for all ViewModels, utility classes, and data layer components
- Instrumented tests for Room DAOs with in-memory database
- Compose UI tests for critical screen interactions
- Manual QA script for notification behavior, reboot persistence, and edge cases
- Test dependency additions (Turbine, MockK, Compose testing)

---

## 2. Dependencies and Build Changes

### 2.1 Version Catalog Additions

**File:** `app/gradle/libs.versions.toml`

Add under `[versions]`:

```toml
mockk = "1.13.13"
turbine = "1.2.0"
roomTesting = "2.6.1"
```

Add under `[libraries]`:

```toml
# Testing
mockk = { group = "io.mockk", name = "mockk", version.ref = "mockk" }
mockk-android = { group = "io.mockk", name = "mockk-android", version.ref = "mockk" }
turbine = { group = "app.cash.turbine", name = "turbine", version.ref = "turbine" }
room-testing = { group = "androidx.room", name = "room-testing", version.ref = "roomTesting" }
```

### 2.2 App Module build.gradle.kts

**File:** `app/app/build.gradle.kts`

Add to the `dependencies` block under Testing:

```kotlin
    // Unit Testing
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.coroutines.test)

    // Instrumented Testing
    androidTestImplementation(libs.mockk.android)
    androidTestImplementation(libs.room.testing)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
```

---

## 3. File Manifest

### 3.1 Unit Tests

Under `app/app/src/test/java/com/ip/dosecue/`:

| File Path | Purpose |
|---|---|
| `data/db/ConvertersTest.kt` | TypeConverter round-trip tests |
| `util/DoseScheduleCalculatorTest.kt` | Schedule calculation logic tests |
| `util/DndHelperTest.kt` | DND window checking tests |
| `util/DataExporterTest.kt` | JSON export format tests |
| `ui/dashboard/DashboardViewModelTest.kt` | Dashboard state building and section categorization |
| `ui/medication/AddEditMedicationViewModelTest.kt` | Validation logic and frequency-time adjustment |
| `ui/history/HistoryViewModelTest.kt` | Adherence calculation tests |

### 3.2 Instrumented Tests

Under `app/app/src/androidTest/java/com/ip/dosecue/`:

| File Path | Purpose |
|---|---|
| `data/db/MedicationDaoTest.kt` | Medication DAO CRUD with in-memory DB |
| `data/db/DoseLogDaoTest.kt` | DoseLog DAO queries with in-memory DB |
| `ui/onboarding/OnboardingScreenTest.kt` | Onboarding UI interaction |
| `ui/dashboard/DashboardScreenTest.kt` | Dashboard rendering and mark-as-taken |
| `ui/action/MedicationActionScreenTest.kt` | TAKEN/Skip/Snooze button interactions |

---

## 4. Unit Test Specifications

### 4.1 ConvertersTest

**File:** `app/app/src/test/java/com/ip/dosecue/data/db/ConvertersTest.kt`

```kotlin
package com.ip.dosecue.data.db

import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.data.model.Frequency
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class ConvertersTest {

    private lateinit var converters: Converters

    @Before
    fun setup() {
        converters = Converters()
    }

    // --- LocalTime List ---

    @Test
    fun `fromLocalTimeList with single time`() {
        val result = converters.fromLocalTimeList(listOf(LocalTime.of(8, 0)))
        assertEquals("08:00", result)
    }

    @Test
    fun `fromLocalTimeList with multiple times`() {
        val result = converters.fromLocalTimeList(
            listOf(LocalTime.of(8, 0), LocalTime.of(18, 30))
        )
        assertEquals("08:00,18:30", result)
    }

    @Test
    fun `toLocalTimeList with valid string`() {
        val result = converters.toLocalTimeList("08:00,18:30")
        assertEquals(listOf(LocalTime.of(8, 0), LocalTime.of(18, 30)), result)
    }

    @Test
    fun `toLocalTimeList with empty string`() {
        val result = converters.toLocalTimeList("")
        assertEquals(emptyList<LocalTime>(), result)
    }

    @Test
    fun `localTimeList round trip`() {
        val original = listOf(LocalTime.of(7, 15), LocalTime.of(12, 0), LocalTime.of(20, 45))
        val serialized = converters.fromLocalTimeList(original)
        val deserialized = converters.toLocalTimeList(serialized)
        assertEquals(original, deserialized)
    }

    // --- DayOfWeek Set ---

    @Test
    fun `fromDayOfWeekSet with multiple days`() {
        val result = converters.fromDayOfWeekSet(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY))
        assertTrue(result.contains("MONDAY"))
        assertTrue(result.contains("FRIDAY"))
    }

    @Test
    fun `toDayOfWeekSet with empty string`() {
        val result = converters.toDayOfWeekSet("")
        assertEquals(emptySet<DayOfWeek>(), result)
    }

    @Test
    fun `dayOfWeekSet round trip`() {
        val original = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY)
        val serialized = converters.fromDayOfWeekSet(original)
        val deserialized = converters.toDayOfWeekSet(serialized)
        assertEquals(original, deserialized)
    }

    // --- Frequency ---

    @Test
    fun `frequency round trip for each value`() {
        Frequency.entries.forEach { freq ->
            val serialized = converters.fromFrequency(freq)
            val deserialized = converters.toFrequency(serialized)
            assertEquals(freq, deserialized)
        }
    }

    // --- DoseStatus ---

    @Test
    fun `doseStatus round trip for each value`() {
        DoseStatus.entries.forEach { status ->
            val serialized = converters.fromDoseStatus(status)
            val deserialized = converters.toDoseStatus(serialized)
            assertEquals(status, deserialized)
        }
    }

    // --- LocalDate ---

    @Test
    fun `localDate round trip`() {
        val date = LocalDate.of(2026, 2, 13)
        val serialized = converters.fromLocalDate(date)
        val deserialized = converters.toLocalDate(serialized)
        assertEquals(date, deserialized)
    }

    @Test
    fun `nullable localDate with null`() {
        val result = converters.fromLocalDateNullable(null)
        assertNull(result)
    }

    @Test
    fun `nullable localDate round trip`() {
        val date = LocalDate.of(2026, 6, 15)
        val serialized = converters.fromLocalDateNullable(date)
        val deserialized = converters.toLocalDateNullable(serialized)
        assertEquals(date, deserialized)
    }
}
```

### 4.2 DoseScheduleCalculatorTest

**File:** `app/app/src/test/java/com/ip/dosecue/util/DoseScheduleCalculatorTest.kt`

```kotlin
package com.ip.dosecue.util

import com.ip.dosecue.data.db.Medication
import com.ip.dosecue.data.model.Frequency
import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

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
        // Day 0 (start): applicable
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, startDate))
        // Day 1: not applicable
        assertFalse(DoseScheduleCalculator.isDateApplicable(med, startDate.plusDays(1)))
        // Day 2: applicable
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, startDate.plusDays(2)))
        // Day 3: not applicable
        assertFalse(DoseScheduleCalculator.isDateApplicable(med, startDate.plusDays(3)))
    }

    @Test
    fun `weekly frequency only on specified days`() {
        val med = createMedication(
            frequency = Frequency.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY),
        )
        // Find a Monday in Feb 2026
        val monday = LocalDate.of(2026, 2, 2) // Monday
        assertTrue(DoseScheduleCalculator.isDateApplicable(med, monday))
        // Tuesday
        assertFalse(DoseScheduleCalculator.isDateApplicable(med, monday.plusDays(1)))
        // Friday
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
}
```

### 4.3 DndHelperTest

**File:** `app/app/src/test/java/com/ip/dosecue/util/DndHelperTest.kt`

```kotlin
package com.ip.dosecue.util

import com.ip.dosecue.data.preferences.UserPreferences
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalTime

class DndHelperTest {

    private fun prefs(
        startHour: Int = 22,
        startMinute: Int = 0,
        endHour: Int = 7,
        endMinute: Int = 0,
    ) = UserPreferences(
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
        assertTrue(DndHelper.isInDndWindow(
            LocalTime.of(14, 0),
            prefs(startHour = 13, startMinute = 0, endHour = 15, endMinute = 0)
        ))
    }

    @Test
    fun `time at 12_00 is not in same-day DND`() {
        assertFalse(DndHelper.isInDndWindow(
            LocalTime.of(12, 0),
            prefs(startHour = 13, startMinute = 0, endHour = 15, endMinute = 0)
        ))
    }

    @Test
    fun `time at 15_00 is not in same-day DND (end is exclusive)`() {
        assertFalse(DndHelper.isInDndWindow(
            LocalTime.of(15, 0),
            prefs(startHour = 13, startMinute = 0, endHour = 15, endMinute = 0)
        ))
    }
}
```

### 4.4 DataExporterTest

**File:** `app/app/src/test/java/com/ip/dosecue/util/DataExporterTest.kt`

```kotlin
package com.ip.dosecue.util

import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.model.DoseStatus
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class DataExporterTest {

    private val exporter = DataExporter()

    @Test
    fun `export empty list produces valid JSON with empty array`() {
        val json = exporter.exportToJson(emptyList())
        val obj = JSONObject(json)
        assertTrue(obj.has("exportDate"))
        assertTrue(obj.has("appVersion"))
        assertEquals(0, obj.getJSONArray("doseLogs").length())
    }

    @Test
    fun `export single log produces correct JSON structure`() {
        val log = DoseLog(
            id = 1,
            medicationId = 10,
            scheduledDate = LocalDate.of(2026, 2, 13),
            scheduledTime = LocalTime.of(8, 0),
            status = DoseStatus.TAKEN,
            actionTimestamp = 1739440800000,
        )
        val json = exporter.exportToJson(listOf(log))
        val obj = JSONObject(json)
        val logs = obj.getJSONArray("doseLogs")
        assertEquals(1, logs.length())

        val logObj = logs.getJSONObject(0)
        assertEquals(10, logObj.getLong("medicationId"))
        assertEquals("2026-02-13", logObj.getString("scheduledDate"))
        assertEquals("08:00", logObj.getString("scheduledTime"))
        assertEquals("TAKEN", logObj.getString("status"))
        assertEquals(1739440800000, logObj.getLong("actionTimestamp"))
    }

    @Test
    fun `export log with null actionTimestamp`() {
        val log = DoseLog(
            id = 1,
            medicationId = 10,
            scheduledDate = LocalDate.of(2026, 2, 13),
            scheduledTime = LocalTime.of(8, 0),
            status = DoseStatus.PENDING,
            actionTimestamp = null,
        )
        val json = exporter.exportToJson(listOf(log))
        val obj = JSONObject(json)
        val logObj = obj.getJSONArray("doseLogs").getJSONObject(0)
        assertTrue(logObj.isNull("actionTimestamp"))
    }
}
```

### 4.5 AddEditMedicationViewModelTest

**File:** `app/app/src/test/java/com/ip/dosecue/ui/medication/AddEditMedicationViewModelTest.kt`

```kotlin
package com.ip.dosecue.ui.medication

import androidx.lifecycle.SavedStateHandle
import com.ip.dosecue.data.model.Frequency
import com.ip.dosecue.data.preferences.UserPreferencesRepository
import com.ip.dosecue.data.repository.MedicationRepository
import com.ip.dosecue.service.alarm.AlarmScheduler
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class AddEditMedicationViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var medicationRepository: MedicationRepository
    private lateinit var userPreferencesRepository: UserPreferencesRepository
    private lateinit var alarmScheduler: AlarmScheduler
    private lateinit var viewModel: AddEditMedicationViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        medicationRepository = mockk(relaxed = true)
        userPreferencesRepository = mockk(relaxed = true)
        alarmScheduler = mockk(relaxed = true)

        viewModel = AddEditMedicationViewModel(
            medicationRepository = medicationRepository,
            userPreferencesRepository = userPreferencesRepository,
            alarmScheduler = alarmScheduler,
            savedStateHandle = SavedStateHandle(),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state has default values`() {
        val state = viewModel.uiState.value
        assertEquals("", state.name)
        assertEquals("", state.dosage)
        assertEquals(Frequency.DAILY, state.frequency)
        assertEquals(1, state.times.size)
        assertFalse(state.isEditing)
        assertFalse(state.isSaving)
    }

    @Test
    fun `name change clears name error`() {
        // Trigger validation to set error
        viewModel.onEvent(AddEditMedicationEvent.Save)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.nameError)

        // Change name
        viewModel.onEvent(AddEditMedicationEvent.NameChanged("Aspirin"))
        assertNull(viewModel.uiState.value.nameError)
        assertEquals("Aspirin", viewModel.uiState.value.name)
    }

    @Test
    fun `frequency change to TWICE_DAILY adjusts to 2 times`() {
        viewModel.onEvent(AddEditMedicationEvent.FrequencyChanged(Frequency.TWICE_DAILY))
        assertEquals(2, viewModel.uiState.value.times.size)
        assertEquals(LocalTime.of(8, 0), viewModel.uiState.value.times[0])
        assertEquals(LocalTime.of(18, 0), viewModel.uiState.value.times[1])
    }

    @Test
    fun `frequency change to DAILY reduces to 1 time`() {
        viewModel.onEvent(AddEditMedicationEvent.FrequencyChanged(Frequency.TWICE_DAILY))
        viewModel.onEvent(AddEditMedicationEvent.FrequencyChanged(Frequency.DAILY))
        assertEquals(1, viewModel.uiState.value.times.size)
    }

    @Test
    fun `cannot remove last time`() {
        assertEquals(1, viewModel.uiState.value.times.size)
        viewModel.onEvent(AddEditMedicationEvent.TimeRemoved(0))
        assertEquals(1, viewModel.uiState.value.times.size) // Still 1
    }

    @Test
    fun `save with blank name shows error`() {
        viewModel.onEvent(AddEditMedicationEvent.DosageChanged("100mg"))
        viewModel.onEvent(AddEditMedicationEvent.Save)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.savedSuccessfully)
    }

    @Test
    fun `save with blank dosage shows error`() {
        viewModel.onEvent(AddEditMedicationEvent.NameChanged("Aspirin"))
        viewModel.onEvent(AddEditMedicationEvent.Save)
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.dosageError)
        assertFalse(viewModel.uiState.value.savedSuccessfully)
    }

    @Test
    fun `valid save sets savedSuccessfully`() {
        coEvery { medicationRepository.insert(any()) } returns 1L
        viewModel.onEvent(AddEditMedicationEvent.NameChanged("Aspirin"))
        viewModel.onEvent(AddEditMedicationEvent.DosageChanged("100mg"))
        viewModel.onEvent(AddEditMedicationEvent.Save)
        testDispatcher.scheduler.advanceUntilIdle()
        assertTrue(viewModel.uiState.value.savedSuccessfully)
    }

    @Test
    fun `day of week toggle adds and removes`() {
        viewModel.onEvent(AddEditMedicationEvent.DayOfWeekToggled(java.time.DayOfWeek.MONDAY))
        assertTrue(viewModel.uiState.value.daysOfWeek.contains(java.time.DayOfWeek.MONDAY))

        viewModel.onEvent(AddEditMedicationEvent.DayOfWeekToggled(java.time.DayOfWeek.MONDAY))
        assertFalse(viewModel.uiState.value.daysOfWeek.contains(java.time.DayOfWeek.MONDAY))
    }
}
```

### 4.6 HistoryViewModelTest (Adherence Calculation)

**File:** `app/app/src/test/java/com/ip/dosecue/ui/history/HistoryViewModelTest.kt`

This test focuses on the adherence calculation logic. Since the private method is not directly testable, extract it or test via public state.

Key test cases:
- 0 logs returns 0% adherence
- All TAKEN returns 100%
- 3 TAKEN + 1 SKIPPED + 1 MISSED = 3/5 = 60%
- PENDING and SNOOZED are excluded from calculation
- Mixed statuses across multiple days aggregate correctly

Implementation approach: Use `Turbine` to test the `uiState` Flow emissions.

```kotlin
// Skeleton -- full implementation follows MockK pattern for repositories
@Test
fun `adherence with all taken is 100 percent`() {
    // Setup: mock doseLogRepository to return 5 TAKEN logs
    // Assert: uiState.weeklyAdherencePercent == 100
}

@Test
fun `adherence excludes pending and snoozed`() {
    // Setup: 3 TAKEN, 1 PENDING, 1 SNOOZED
    // Assert: adherence = 3/3 = 100% (only resolved doses counted)
}

@Test
fun `adherence with mixed statuses calculates correctly`() {
    // Setup: 3 TAKEN, 1 SKIPPED, 1 MISSED
    // Assert: adherence = 3/5 = 60%
}
```

---

## 5. Instrumented Test Specifications

### 5.1 MedicationDaoTest

**File:** `app/app/src/androidTest/java/com/ip/dosecue/data/db/MedicationDaoTest.kt`

```kotlin
package com.ip.dosecue.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.data.model.Frequency
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class MedicationDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var dao: MedicationDao

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        dao = database.medicationDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun testMedication(
        id: Long = 0,
        name: String = "Aspirin",
        isActive: Boolean = true,
    ) = Medication(
        id = id,
        name = name,
        dosage = "100mg",
        frequency = Frequency.DAILY,
        times = listOf(LocalTime.of(8, 0)),
        daysOfWeek = emptySet(),
        startDate = LocalDate.of(2026, 1, 1),
        endDate = null,
        notes = "",
        isActive = isActive,
    )

    @Test
    fun insertAndGetById() = runTest {
        val id = dao.insert(testMedication())
        val result = dao.getById(id)
        assertNotNull(result)
        assertEquals("Aspirin", result!!.name)
        assertEquals("100mg", result.dosage)
    }

    @Test
    fun getAllActive_excludesInactive() = runTest {
        dao.insert(testMedication(name = "Active Med", isActive = true))
        dao.insert(testMedication(name = "Inactive Med", isActive = false))

        val active = dao.getAllActive().first()
        assertEquals(1, active.size)
        assertEquals("Active Med", active[0].name)
    }

    @Test
    fun getAll_includesInactive() = runTest {
        dao.insert(testMedication(name = "Active Med", isActive = true))
        dao.insert(testMedication(name = "Inactive Med", isActive = false))

        val all = dao.getAll().first()
        assertEquals(2, all.size)
    }

    @Test
    fun update_changesFields() = runTest {
        val id = dao.insert(testMedication())
        val med = dao.getById(id)!!
        dao.update(med.copy(name = "Updated Name"))

        val updated = dao.getById(id)
        assertEquals("Updated Name", updated!!.name)
    }

    @Test
    fun delete_removesMedication() = runTest {
        val id = dao.insert(testMedication())
        val med = dao.getById(id)!!
        dao.delete(med)

        val result = dao.getById(id)
        assertNull(result)
    }

    @Test
    fun getAllActive_sortedByName() = runTest {
        dao.insert(testMedication(name = "Zebra"))
        dao.insert(testMedication(name = "Alpha"))
        dao.insert(testMedication(name = "Middle"))

        val active = dao.getAllActive().first()
        assertEquals(listOf("Alpha", "Middle", "Zebra"), active.map { it.name })
    }
}
```

### 5.2 DoseLogDaoTest

**File:** `app/app/src/androidTest/java/com/ip/dosecue/data/db/DoseLogDaoTest.kt`

```kotlin
package com.ip.dosecue.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.data.model.Frequency
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class DoseLogDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var medicationDao: MedicationDao
    private lateinit var doseLogDao: DoseLogDao
    private var testMedicationId: Long = 0

    @Before
    fun setup() = runTest {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java,
        ).allowMainThreadQueries().build()
        medicationDao = database.medicationDao()
        doseLogDao = database.doseLogDao()

        // Insert a test medication (required by FK constraint)
        testMedicationId = medicationDao.insert(
            Medication(
                name = "Test Med",
                dosage = "1 tab",
                frequency = Frequency.DAILY,
                times = listOf(LocalTime.of(8, 0)),
                daysOfWeek = emptySet(),
                startDate = LocalDate.of(2026, 1, 1),
                endDate = null,
                notes = "",
            )
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun testLog(
        date: LocalDate = LocalDate.of(2026, 2, 13),
        time: LocalTime = LocalTime.of(8, 0),
        status: DoseStatus = DoseStatus.PENDING,
    ) = DoseLog(
        medicationId = testMedicationId,
        scheduledDate = date,
        scheduledTime = time,
        status = status,
        actionTimestamp = null,
    )

    @Test
    fun insertAndGetById() = runTest {
        val id = doseLogDao.insert(testLog())
        val result = doseLogDao.getById(id)
        assertNotNull(result)
        assertEquals(testMedicationId, result!!.medicationId)
    }

    @Test
    fun getByDate_returnsOnlyMatchingDate() = runTest {
        doseLogDao.insert(testLog(date = LocalDate.of(2026, 2, 13)))
        doseLogDao.insert(testLog(date = LocalDate.of(2026, 2, 14)))

        val results = doseLogDao.getByDate(LocalDate.of(2026, 2, 13)).first()
        assertEquals(1, results.size)
    }

    @Test
    fun getByDateRange_inclusive() = runTest {
        doseLogDao.insert(testLog(date = LocalDate.of(2026, 2, 10)))
        doseLogDao.insert(testLog(date = LocalDate.of(2026, 2, 12)))
        doseLogDao.insert(testLog(date = LocalDate.of(2026, 2, 15)))

        val results = doseLogDao.getByDateRange(
            LocalDate.of(2026, 2, 10),
            LocalDate.of(2026, 2, 14),
        ).first()
        assertEquals(2, results.size)
    }

    @Test
    fun updateStatus_changesStatusAndTimestamp() = runTest {
        val id = doseLogDao.insert(testLog())
        val timestamp = System.currentTimeMillis()
        doseLogDao.updateStatus(id, DoseStatus.TAKEN, timestamp)

        val result = doseLogDao.getById(id)
        assertEquals(DoseStatus.TAKEN, result!!.status)
        assertEquals(timestamp, result.actionTimestamp)
    }

    @Test
    fun deleteAll_removesEverything() = runTest {
        doseLogDao.insert(testLog(date = LocalDate.of(2026, 2, 13)))
        doseLogDao.insert(testLog(date = LocalDate.of(2026, 2, 14)))
        doseLogDao.deleteAll()

        val results = doseLogDao.getByDateRange(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 12, 31),
        ).first()
        assertEquals(0, results.size)
    }

    @Test
    fun cascadeDelete_removesDoseLogsWhenMedicationDeleted() = runTest {
        doseLogDao.insert(testLog())
        val med = medicationDao.getById(testMedicationId)!!
        medicationDao.delete(med)

        val results = doseLogDao.getByDate(LocalDate.of(2026, 2, 13)).first()
        assertEquals(0, results.size)
    }

    @Test
    fun getAdherenceSummary_groupsByDateAndStatus() = runTest {
        doseLogDao.insert(testLog(status = DoseStatus.TAKEN))
        doseLogDao.insert(testLog(status = DoseStatus.TAKEN, time = LocalTime.of(12, 0)))
        doseLogDao.insert(testLog(status = DoseStatus.SKIPPED, time = LocalTime.of(18, 0)))

        val summaries = doseLogDao.getAdherenceSummary(
            LocalDate.of(2026, 2, 13),
            LocalDate.of(2026, 2, 13),
        )
        assertEquals(2, summaries.size) // TAKEN and SKIPPED groups
        val takenSummary = summaries.find { it.status == DoseStatus.TAKEN }
        assertEquals(2, takenSummary!!.count)
    }
}
```

---

## 6. Compose UI Test Specifications

### 6.1 OnboardingScreenTest

**File:** `app/app/src/androidTest/java/com/ip/dosecue/ui/onboarding/OnboardingScreenTest.kt`

```kotlin
package com.ip.dosecue.ui.onboarding

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.ip.dosecue.ui.theme.DoseCueTheme
import org.junit.Rule
import org.junit.Test

class OnboardingScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun onboardingScreen_displaysWelcomeText() {
        composeTestRule.setContent {
            DoseCueTheme {
                OnboardingScreen(
                    onAddMedication = {},
                    onSkip = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Welcome to DoseCue").assertIsDisplayed()
    }

    @Test
    fun onboardingScreen_addMedicationButton_isClickable() {
        var clicked = false
        composeTestRule.setContent {
            DoseCueTheme {
                OnboardingScreen(
                    onAddMedication = { clicked = true },
                    onSkip = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText("Add Your First Medication")
            .performClick()

        assert(clicked)
    }

    @Test
    fun onboardingScreen_skipButton_isClickable() {
        var skipped = false
        composeTestRule.setContent {
            DoseCueTheme {
                OnboardingScreen(
                    onAddMedication = {},
                    onSkip = { skipped = true },
                )
            }
        }

        composeTestRule
            .onNodeWithText("Skip for Now")
            .performClick()

        assert(skipped)
    }
}
```

### 6.2 MedicationActionScreenTest

Key test cases:
- TAKEN button is displayed and clickable
- Skip button is displayed
- Snooze button is displayed
- Medication name and dosage are displayed
- After action, screen navigates back (verify `actionCompleted` is set)

These tests require Hilt test setup or manual ViewModel injection. Use `@HiltAndroidTest` with Compose test rule.

---

## 7. Manual QA Script

### 7.1 Notification Behavior

| # | Step | Expected Result |
|---|---|---|
| 1 | Add a medication with reminder time 5 minutes from now | Medication saved successfully |
| 2 | Lock the phone and wait | Notification appears on lock screen approximately at scheduled time |
| 3 | Tap the notification body | App opens to MedicationActionScreen showing correct medication |
| 4 | Tap "TAKEN" | Checkmark animation plays, screen returns to dashboard, dose shown as Completed |
| 5 | Repeat step 1 with new medication | |
| 6 | Ignore the notification for 10+ minutes | A second notification appears (escalation) |
| 7 | Ignore for 30+ more minutes | A silent badge notification appears; dose log marked as MISSED |

### 7.2 Notification Actions

| # | Step | Expected Result |
|---|---|---|
| 1 | When notification appears, tap "Taken" button directly | Notification dismissed, dose logged as TAKEN |
| 2 | When notification appears, tap "Skip" button | Notification dismissed, dose logged as SKIPPED |
| 3 | When notification appears, tap "Snooze" button | Notification dismissed; new notification appears after snooze duration |

### 7.3 Boot Persistence

| # | Step | Expected Result |
|---|---|---|
| 1 | Add a medication with reminder 1 hour from now | |
| 2 | Reboot the device | |
| 3 | Wait for the scheduled time | Notification appears correctly after reboot |

### 7.4 Multiple Medications

| # | Step | Expected Result |
|---|---|---|
| 1 | Add 3 medications all scheduled at the same time | |
| 2 | Wait for the scheduled time | 3 separate notifications appear |
| 3 | Tap "Taken" on each individually | Each notification dismissed individually; all 3 shown as Completed on dashboard |

### 7.5 Onboarding Flow

| # | Step | Expected Result |
|---|---|---|
| 1 | Fresh install / clear data | |
| 2 | Launch app | Onboarding screen displayed |
| 3 | Tap "Add Your First Medication" | Navigate to add medication form |
| 4 | Fill in name + dosage, tap Save | Navigate to dashboard; onboarding not shown again |
| 5 | Close and reopen app | Dashboard shown directly (not onboarding) |

### 7.6 History and Editing

| # | Step | Expected Result |
|---|---|---|
| 1 | After taking several doses over multiple days | |
| 2 | Navigate to History tab | Weekly and monthly adherence shown |
| 3 | Tap a day in the bar chart | Day expands to show individual dose logs |
| 4 | Tap a dose log entry | Edit dialog appears |
| 5 | Change status from MISSED to TAKEN | Status updates; adherence percentage recalculates |

### 7.7 Settings

| # | Step | Expected Result |
|---|---|---|
| 1 | Navigate to Settings tab | Settings screen with all sections displayed |
| 2 | Toggle sound off | Preference saved; next notification is silent |
| 3 | Change snooze to 30 min | Next snooze waits 30 minutes |
| 4 | Tap Export | Share sheet opens with JSON file |
| 5 | Tap Clear History, then confirm | All dose logs deleted; History tab shows 0% |

### 7.8 Dark Mode

| # | Step | Expected Result |
|---|---|---|
| 1 | Enable dark mode in device settings | |
| 2 | Open each screen in the app | All screens render correctly with dark backgrounds and light text |
| 3 | Verify bar chart, progress bar, buttons are visible | No invisible or indistinguishable elements |

### 7.9 Edge Cases

| # | Step | Expected Result |
|---|---|---|
| 1 | Set DND window, schedule medication within DND | Notification is suppressed during DND |
| 2 | Delete a medication from the list | Medication removed, its alarms cancelled, its dose logs deleted (cascade) |
| 3 | Rotate device while filling medication form | Form data preserved |
| 4 | Open app after midnight without reopening | Dashboard shows previous day's data; switching tabs and back refreshes to new day |

---

## 8. Verification Criteria

1. **All unit tests pass:** `./gradlew test` succeeds with 0 failures
2. **All instrumented tests pass:** `./gradlew connectedAndroidTest` succeeds with 0 failures
3. **All manual QA items pass:** No unexpected behaviors found
4. **Code coverage:** Aim for 80%+ on utility classes and ViewModels (use JaCoCo if desired)
5. **No regressions:** All features from Phases 0-7 continue to work as specified

---

## 9. Dependency on Other Phases

This is the final phase. No subsequent phases depend on it.

**Do not change after this phase without updating tests:**
- Any ViewModel public API changes require corresponding test updates
- Any DAO query changes require instrumented test updates
- Any Composable signature changes require UI test updates
