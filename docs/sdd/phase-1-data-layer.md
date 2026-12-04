# Phase 1: Data Layer

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Implement all local persistence (Room database, DataStore preferences) and repository classes that the rest of the application depends on for medication data and user settings.

**Prerequisites:** Phase 0 complete (Hilt setup, version catalog, core library desugaring).

**Deliverables:**
- `Medication` and `DoseLog` Room entities with type converters
- `Frequency` and `DoseStatus` enums
- `MedicationDao` and `DoseLogDao` interfaces
- `AppDatabase` Room database class
- `MedicationRepository` and `DoseLogRepository`
- `UserPreferencesRepository` with DataStore
- Hilt `DatabaseModule` providing all database dependencies
- Unit tests for DAOs and repositories

---

## 2. Dependencies and Build Changes

### 2.1 App Module build.gradle.kts

**File:** `app/app/build.gradle.kts`

Add to the `dependencies` block (after the Coroutines section, before Testing):

```kotlin
    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // DataStore
    implementation(libs.datastore.preferences)
```

Add KSP Room schema export configuration. Insert inside the `android { }` block, after `buildFeatures`:

```kotlin
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
```

### 2.2 No Other Build Changes

All library aliases and versions are already declared in `libs.versions.toml` from Phase 0. No changes to the version catalog, root build file, or manifest.

---

## 3. File Manifest

All source files under `app/app/src/main/java/com/ip/dosecue/`.

| File Path | Action | Purpose |
|---|---|---|
| `data/model/Frequency.kt` | CREATE | Frequency enum (DAILY, TWICE_DAILY, etc.) |
| `data/model/DoseStatus.kt` | CREATE | DoseStatus enum (PENDING, TAKEN, SKIPPED, MISSED, SNOOZED) |
| `data/db/Medication.kt` | CREATE | Room entity for medications |
| `data/db/DoseLog.kt` | CREATE | Room entity for dose log entries |
| `data/db/AdherenceSummary.kt` | CREATE | Data class for adherence aggregation query result |
| `data/db/MedicationDao.kt` | CREATE | DAO interface for Medication CRUD |
| `data/db/DoseLogDao.kt` | CREATE | DAO interface for DoseLog queries |
| `data/db/Converters.kt` | CREATE | Room type converters for java.time types and enums |
| `data/db/AppDatabase.kt` | CREATE | Room database definition |
| `data/repository/MedicationRepository.kt` | CREATE | Repository wrapping MedicationDao |
| `data/repository/DoseLogRepository.kt` | CREATE | Repository wrapping DoseLogDao |
| `data/preferences/PreferenceKeys.kt` | CREATE | DataStore preference key constants |
| `data/preferences/UserPreferences.kt` | CREATE | Data class representing user preference state |
| `data/preferences/UserPreferencesRepository.kt` | CREATE | Repository for reading/writing DataStore |
| `di/DatabaseModule.kt` | CREATE | Hilt module providing Room database and DAOs |

**Test files** under `app/app/src/test/java/com/ip/dosecue/`:

| File Path | Action | Purpose |
|---|---|---|
| `data/db/MedicationDaoTest.kt` | CREATE | Unit tests for MedicationDao |
| `data/db/DoseLogDaoTest.kt` | CREATE | Unit tests for DoseLogDao |
| `data/db/ConvertersTest.kt` | CREATE | Unit tests for type converters |

**Test files** under `app/app/src/androidTest/java/com/ip/dosecue/`:

| File Path | Action | Purpose |
|---|---|---|
| `data/db/MedicationDaoInstrumentedTest.kt` | CREATE | Instrumented tests for MedicationDao with in-memory DB |
| `data/db/DoseLogDaoInstrumentedTest.kt` | CREATE | Instrumented tests for DoseLogDao with in-memory DB |

---

## 4. Data Contracts

### 4.1 Frequency Enum

**File:** `data/model/Frequency.kt`

```kotlin
package com.ip.dosecue.data.model

enum class Frequency {
    DAILY,
    TWICE_DAILY,
    EVERY_OTHER_DAY,
    WEEKLY,
    CUSTOM,
}
```

**Semantics:**
- `DAILY`: Once per day at specified time(s). `times` list has exactly 1 entry.
- `TWICE_DAILY`: Twice per day. `times` list has exactly 2 entries.
- `EVERY_OTHER_DAY`: Once every other day. `times` list has 1 entry. The app calculates applicable days from `startDate`.
- `WEEKLY`: Once per week. `times` list has 1 entry. `daysOfWeek` specifies which day.
- `CUSTOM`: User-defined days of week. `times` list has 1+ entries. `daysOfWeek` specifies which days.

### 4.2 DoseStatus Enum

**File:** `data/model/DoseStatus.kt`

```kotlin
package com.ip.dosecue.data.model

enum class DoseStatus {
    PENDING,
    TAKEN,
    SKIPPED,
    MISSED,
    SNOOZED,
}
```

**State transitions:**
- `PENDING` -> `TAKEN` (user taps "Taken")
- `PENDING` -> `SKIPPED` (user taps "Skip")
- `PENDING` -> `SNOOZED` (user taps "Snooze")
- `PENDING` -> `MISSED` (escalation timeout reached with no action)
- `SNOOZED` -> `TAKEN` (user takes after snooze reminder)
- `SNOOZED` -> `SKIPPED` (user skips after snooze reminder)
- `SNOOZED` -> `MISSED` (no action after snooze reminder)

### 4.3 Medication Entity

**File:** `data/db/Medication.kt`

```kotlin
package com.ip.dosecue.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ip.dosecue.data.model.Frequency
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Entity(tableName = "medications")
data class Medication(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val dosage: String,
    val frequency: Frequency,
    val times: List<LocalTime>,
    val daysOfWeek: Set<DayOfWeek>,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val notes: String,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)
```

**Field details:**

| Field | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | Auto-generated PK | 0 means "not yet persisted" |
| `name` | `String` | Non-empty | Medication name, e.g., "Aspirin" |
| `dosage` | `String` | Non-empty | Free text, e.g., "100mg", "1 tablet" |
| `frequency` | `Frequency` | Enum | Stored as String via TypeConverter |
| `times` | `List<LocalTime>` | Non-empty | Stored as comma-separated String via TypeConverter. Count depends on frequency. |
| `daysOfWeek` | `Set<DayOfWeek>` | Can be empty | Used for WEEKLY and CUSTOM. Empty for DAILY/TWICE_DAILY/EVERY_OTHER_DAY. Stored as comma-separated String. |
| `startDate` | `LocalDate` | Required | When medication schedule begins |
| `endDate` | `LocalDate?` | Nullable | Null means ongoing/indefinite |
| `notes` | `String` | Can be empty | Optional notes like "Take with food" |
| `isActive` | `Boolean` | Default true | Soft delete / pause mechanism |
| `createdAt` | `Long` | Epoch millis | Auto-set on creation |

### 4.4 DoseLog Entity

**File:** `data/db/DoseLog.kt`

```kotlin
package com.ip.dosecue.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ip.dosecue.data.model.DoseStatus
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "dose_logs",
    foreignKeys = [
        ForeignKey(
            entity = Medication::class,
            parentColumns = ["id"],
            childColumns = ["medicationId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("medicationId"),
        Index("scheduledDate"),
    ],
)
data class DoseLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val medicationId: Long,
    val scheduledDate: LocalDate,
    val scheduledTime: LocalTime,
    val status: DoseStatus,
    val actionTimestamp: Long?,
    val createdAt: Long = System.currentTimeMillis(),
)
```

**Field details:**

| Field | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `Long` | Auto-generated PK | |
| `medicationId` | `Long` | FK to medications.id | CASCADE delete: deleting a medication deletes its logs |
| `scheduledDate` | `LocalDate` | Required | The date this dose was scheduled for |
| `scheduledTime` | `LocalTime` | Required | The time this dose was scheduled for |
| `status` | `DoseStatus` | Enum | Current status of this dose |
| `actionTimestamp` | `Long?` | Nullable epoch millis | When the user acted (took/skipped/etc). Null while PENDING. |
| `createdAt` | `Long` | Epoch millis | When this log entry was created |

**Indices:**
- `medicationId`: Speeds up cascade deletes and per-medication queries
- `scheduledDate`: Speeds up date-range queries (dashboard, history)

### 4.5 AdherenceSummary

**File:** `data/db/AdherenceSummary.kt`

```kotlin
package com.ip.dosecue.data.db

import com.ip.dosecue.data.model.DoseStatus
import java.time.LocalDate

data class AdherenceSummary(
    val scheduledDate: LocalDate,
    val status: DoseStatus,
    val count: Int,
)
```

This is a POJO returned by a Room aggregation query. It is NOT an entity. Room maps query result columns to these fields by name.

### 4.6 Type Converters

**File:** `data/db/Converters.kt`

```kotlin
package com.ip.dosecue.data.db

import androidx.room.TypeConverter
import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.data.model.Frequency
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class Converters {

    // --- LocalTime List ---

    @TypeConverter
    fun fromLocalTimeList(times: List<LocalTime>): String {
        return times.joinToString(",") { it.toString() }
    }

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
    fun fromDayOfWeekSet(days: Set<DayOfWeek>): String {
        return days.joinToString(",") { it.name }
    }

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
```

**Storage format examples:**
- `List<LocalTime>` with `[08:00, 18:00]` -> `"08:00,18:00"`
- `Set<DayOfWeek>` with `{MONDAY, WEDNESDAY, FRIDAY}` -> `"MONDAY,WEDNESDAY,FRIDAY"`
- `LocalDate` `2026-02-13` -> `"2026-02-13"`
- `Frequency.DAILY` -> `"DAILY"`

---

## 5. DAO Interfaces

### 5.1 MedicationDao

**File:** `data/db/MedicationDao.kt`

```kotlin
package com.ip.dosecue.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(medication: Medication): Long

    @Update
    suspend fun update(medication: Medication)

    @Delete
    suspend fun delete(medication: Medication)

    @Query("SELECT * FROM medications WHERE id = :id")
    suspend fun getById(id: Long): Medication?

    @Query("SELECT * FROM medications WHERE id = :id")
    fun observeById(id: Long): Flow<Medication?>

    @Query("SELECT * FROM medications WHERE isActive = 1 ORDER BY name ASC")
    fun getAllActive(): Flow<List<Medication>>

    @Query("SELECT * FROM medications ORDER BY name ASC")
    fun getAll(): Flow<List<Medication>>
}
```

**Method details:**

| Method | Return | Suspend | Notes |
|---|---|---|---|
| `insert` | `Long` (generated ID) | Yes | Uses REPLACE strategy for upsert behavior |
| `update` | `Unit` | Yes | Updates all fields by PK match |
| `delete` | `Unit` | Yes | Deletes by PK match. Cascade deletes related DoseLog entries. |
| `getById` | `Medication?` | Yes | One-shot query. Null if not found. |
| `observeById` | `Flow<Medication?>` | No | Reactive stream. Emits null if deleted. |
| `getAllActive` | `Flow<List<Medication>>` | No | Only medications with `isActive = true`. Sorted by name. |
| `getAll` | `Flow<List<Medication>>` | No | All medications regardless of active status. |

### 5.2 DoseLogDao

**File:** `data/db/DoseLogDao.kt`

```kotlin
package com.ip.dosecue.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ip.dosecue.data.model.DoseStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DoseLogDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doseLog: DoseLog): Long

    @Update
    suspend fun update(doseLog: DoseLog)

    @Query("SELECT * FROM dose_logs WHERE id = :id")
    suspend fun getById(id: Long): DoseLog?

    @Query("SELECT * FROM dose_logs WHERE scheduledDate = :date ORDER BY scheduledTime ASC")
    fun getByDate(date: LocalDate): Flow<List<DoseLog>>

    @Query(
        "SELECT * FROM dose_logs WHERE medicationId = :medicationId AND scheduledDate = :date"
    )
    suspend fun getByMedicationAndDate(medicationId: Long, date: LocalDate): List<DoseLog>

    @Query(
        """
        SELECT * FROM dose_logs 
        WHERE scheduledDate BETWEEN :startDate AND :endDate 
        ORDER BY scheduledDate ASC, scheduledTime ASC
        """
    )
    fun getByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DoseLog>>

    @Query(
        """
        SELECT scheduledDate, status, COUNT(*) as count 
        FROM dose_logs 
        WHERE scheduledDate BETWEEN :startDate AND :endDate 
        GROUP BY scheduledDate, status
        """
    )
    suspend fun getAdherenceSummary(
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<AdherenceSummary>

    @Query(
        """
        SELECT * FROM dose_logs 
        WHERE medicationId = :medicationId 
        AND scheduledDate = :date 
        AND scheduledTime = :time
        LIMIT 1
        """
    )
    suspend fun getByMedicationDateAndTime(
        medicationId: Long,
        date: LocalDate,
        time: String,
    ): DoseLog?

    @Query(
        """
        UPDATE dose_logs SET status = :status, actionTimestamp = :actionTimestamp 
        WHERE id = :id
        """
    )
    suspend fun updateStatus(id: Long, status: DoseStatus, actionTimestamp: Long)

    @Query("DELETE FROM dose_logs")
    suspend fun deleteAll()
}
```

**Key query explanations:**

- `getByDate`: Returns all dose logs for a specific date as a reactive Flow. Used by the dashboard (Phase 4) to show today's doses.
- `getByDateRange`: Returns logs within a date range. Used by history screen (Phase 5).
- `getAdherenceSummary`: Aggregates dose counts by date and status. Returns one row per (date, status) combination. Example output for one day with 3 taken and 1 skipped: `[(2026-02-13, TAKEN, 3), (2026-02-13, SKIPPED, 1)]`.
- `getByMedicationDateAndTime`: Finds a specific dose log entry. Used by the notification engine (Phase 3) to check if a log already exists before creating one. The `time` parameter is a String because Room's `@Query` does not directly support `LocalTime` parameters in WHERE clauses with type converters; pass `localTime.toString()`.
- `updateStatus`: Partial update for just status and timestamp. More efficient than full entity update for notification actions.

---

## 6. Database Definition

### 6.1 AppDatabase

**File:** `data/db/AppDatabase.kt`

```kotlin
package com.ip.dosecue.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Medication::class, DoseLog::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun medicationDao(): MedicationDao
    abstract fun doseLogDao(): DoseLogDao
}
```

- `exportSchema = true` generates a JSON schema file in `app/schemas/` for migration verification.
- Version 1 is the initial schema. Future phases do not alter the schema.

### 6.2 DatabaseModule (Hilt)

**File:** `di/DatabaseModule.kt`

```kotlin
package com.ip.dosecue.di

import android.content.Context
import androidx.room.Room
import com.ip.dosecue.data.db.AppDatabase
import com.ip.dosecue.data.db.DoseLogDao
import com.ip.dosecue.data.db.MedicationDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "dosecue_database",
        ).build()
    }

    @Provides
    fun provideMedicationDao(database: AppDatabase): MedicationDao {
        return database.medicationDao()
    }

    @Provides
    fun provideDoseLogDao(database: AppDatabase): DoseLogDao {
        return database.doseLogDao()
    }
}
```

**Notes:**
- Database is `@Singleton` scoped: one instance for the entire app lifecycle.
- DAOs are NOT singleton scoped: Room creates lightweight proxies, no benefit to caching them.
- Database name is `"dosecue_database"`. Changing this in a future phase would lose existing data.

---

## 7. Repository Layer

### 7.1 MedicationRepository

**File:** `data/repository/MedicationRepository.kt`

```kotlin
package com.ip.dosecue.data.repository

import com.ip.dosecue.data.db.Medication
import com.ip.dosecue.data.db.MedicationDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MedicationRepository @Inject constructor(
    private val medicationDao: MedicationDao,
) {
    fun getAllActive(): Flow<List<Medication>> = medicationDao.getAllActive()

    fun getAll(): Flow<List<Medication>> = medicationDao.getAll()

    fun observeById(id: Long): Flow<Medication?> = medicationDao.observeById(id)

    suspend fun getById(id: Long): Medication? = medicationDao.getById(id)

    suspend fun insert(medication: Medication): Long = medicationDao.insert(medication)

    suspend fun update(medication: Medication) = medicationDao.update(medication)

    suspend fun delete(medication: Medication) = medicationDao.delete(medication)
}
```

### 7.2 DoseLogRepository

**File:** `data/repository/DoseLogRepository.kt`

```kotlin
package com.ip.dosecue.data.repository

import com.ip.dosecue.data.db.AdherenceSummary
import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.db.DoseLogDao
import com.ip.dosecue.data.model.DoseStatus
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject

class DoseLogRepository @Inject constructor(
    private val doseLogDao: DoseLogDao,
) {
    fun getByDate(date: LocalDate): Flow<List<DoseLog>> =
        doseLogDao.getByDate(date)

    fun getByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<DoseLog>> =
        doseLogDao.getByDateRange(startDate, endDate)

    suspend fun getByMedicationAndDate(medicationId: Long, date: LocalDate): List<DoseLog> =
        doseLogDao.getByMedicationAndDate(medicationId, date)

    suspend fun getByMedicationDateAndTime(
        medicationId: Long,
        date: LocalDate,
        time: String,
    ): DoseLog? = doseLogDao.getByMedicationDateAndTime(medicationId, date, time)

    suspend fun getAdherenceSummary(
        startDate: LocalDate,
        endDate: LocalDate,
    ): List<AdherenceSummary> = doseLogDao.getAdherenceSummary(startDate, endDate)

    suspend fun getById(id: Long): DoseLog? = doseLogDao.getById(id)

    suspend fun insert(doseLog: DoseLog): Long = doseLogDao.insert(doseLog)

    suspend fun update(doseLog: DoseLog) = doseLogDao.update(doseLog)

    suspend fun updateStatus(id: Long, status: DoseStatus, actionTimestamp: Long) =
        doseLogDao.updateStatus(id, status, actionTimestamp)

    suspend fun deleteAll() = doseLogDao.deleteAll()
}
```

---

## 8. DataStore Preferences

### 8.1 PreferenceKeys

**File:** `data/preferences/PreferenceKeys.kt`

```kotlin
package com.ip.dosecue.data.preferences

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferenceKeys {
    val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val SNOOZE_DURATION_MINUTES = intPreferencesKey("snooze_duration_minutes")
    val DND_START_HOUR = intPreferencesKey("dnd_start_hour")
    val DND_START_MINUTE = intPreferencesKey("dnd_start_minute")
    val DND_END_HOUR = intPreferencesKey("dnd_end_hour")
    val DND_END_MINUTE = intPreferencesKey("dnd_end_minute")
    val TIMEZONE_ID = stringPreferencesKey("timezone_id")
    val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
    val NOTIFICATION_TONE_URI = stringPreferencesKey("notification_tone_uri")
}
```

### 8.2 UserPreferences Data Class

**File:** `data/preferences/UserPreferences.kt`

```kotlin
package com.ip.dosecue.data.preferences

import java.util.TimeZone

data class UserPreferences(
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val snoozeDurationMinutes: Int = 15,
    val dndStartHour: Int = 22,
    val dndStartMinute: Int = 0,
    val dndEndHour: Int = 7,
    val dndEndMinute: Int = 0,
    val timezoneId: String = TimeZone.getDefault().id,
    val onboardingComplete: Boolean = false,
    val notificationToneUri: String? = null,
)
```

**Defaults rationale:**
- Sound and vibration on by default (medication reminders should not be silent)
- 15-minute snooze is the most commonly used interval
- DND window 10 PM to 7 AM matches typical sleep schedules
- Timezone defaults to device timezone
- Onboarding not complete on first launch

### 8.3 UserPreferencesRepository

**File:** `data/preferences/UserPreferencesRepository.kt`

```kotlin
package com.ip.dosecue.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences"
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            soundEnabled = prefs[PreferenceKeys.SOUND_ENABLED] ?: true,
            vibrationEnabled = prefs[PreferenceKeys.VIBRATION_ENABLED] ?: true,
            snoozeDurationMinutes = prefs[PreferenceKeys.SNOOZE_DURATION_MINUTES] ?: 15,
            dndStartHour = prefs[PreferenceKeys.DND_START_HOUR] ?: 22,
            dndStartMinute = prefs[PreferenceKeys.DND_START_MINUTE] ?: 0,
            dndEndHour = prefs[PreferenceKeys.DND_END_HOUR] ?: 7,
            dndEndMinute = prefs[PreferenceKeys.DND_END_MINUTE] ?: 0,
            timezoneId = prefs[PreferenceKeys.TIMEZONE_ID] ?: TimeZone.getDefault().id,
            onboardingComplete = prefs[PreferenceKeys.ONBOARDING_COMPLETE] ?: false,
            notificationToneUri = prefs[PreferenceKeys.NOTIFICATION_TONE_URI],
        )
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.SOUND_ENABLED] = enabled }
    }

    suspend fun updateVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferenceKeys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun updateSnoozeDuration(minutes: Int) {
        context.dataStore.edit { it[PreferenceKeys.SNOOZE_DURATION_MINUTES] = minutes }
    }

    suspend fun updateDndWindow(
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
    ) {
        context.dataStore.edit { prefs ->
            prefs[PreferenceKeys.DND_START_HOUR] = startHour
            prefs[PreferenceKeys.DND_START_MINUTE] = startMinute
            prefs[PreferenceKeys.DND_END_HOUR] = endHour
            prefs[PreferenceKeys.DND_END_MINUTE] = endMinute
        }
    }

    suspend fun updateTimezone(timezoneId: String) {
        context.dataStore.edit { it[PreferenceKeys.TIMEZONE_ID] = timezoneId }
    }

    suspend fun setOnboardingComplete() {
        context.dataStore.edit { it[PreferenceKeys.ONBOARDING_COMPLETE] = true }
    }

    suspend fun updateNotificationToneUri(uri: String?) {
        context.dataStore.edit { prefs ->
            if (uri != null) {
                prefs[PreferenceKeys.NOTIFICATION_TONE_URI] = uri
            } else {
                prefs.remove(PreferenceKeys.NOTIFICATION_TONE_URI)
            }
        }
    }
}
```

**Notes:**
- `@Singleton` ensures only one DataStore instance exists. The `preferencesDataStore` delegate is a top-level property extension, which is fine because DataStore handles concurrent access internally.
- Each update method runs within `edit { }` which is transactional.
- `updateDndWindow` updates all four DND fields atomically in a single transaction.
- `updateNotificationToneUri` removes the key if null (restoring default behavior).

---

## 9. Architecture Diagram

```mermaid
flowchart TD
    subgraph di [Dependency Injection]
        DatabaseModule
    end

    subgraph db [Room Database]
        AppDatabase --> MedicationDao
        AppDatabase --> DoseLogDao
        Converters["Converters\nTypeConverters"]
    end

    subgraph repo [Repositories]
        MedicationRepository --> MedicationDao
        DoseLogRepository --> DoseLogDao
        UserPreferencesRepository --> DataStore["DataStore\nPreferences"]
    end

    subgraph model [Domain Models]
        Medication
        DoseLog
        Frequency
        DoseStatus
        UserPreferences
        AdherenceSummary
    end

    DatabaseModule --> AppDatabase
    MedicationDao --> Medication
    DoseLogDao --> DoseLog
    DoseLogDao --> AdherenceSummary
```

---

## 10. Error Handling and Edge Cases

| Scenario | Handling |
|---|---|
| Database file corrupted | Room throws `IllegalStateException`. No fallback in v1; the app crashes. Future: add `.fallbackToDestructiveMigration()` if acceptable. |
| Empty `times` list stored as empty string | `toLocalTimeList("")` returns `emptyList()`. Validation in Phase 2 prevents saving a medication with no times. |
| Empty `daysOfWeek` stored as empty string | `toDayOfWeekSet("")` returns `emptySet()`. Valid for DAILY frequency. |
| Invalid enum string in DB | `Frequency.valueOf()` / `DoseStatus.valueOf()` throw `IllegalArgumentException`. This should never happen with proper insert logic. |
| DataStore read failure | `dataStore.data` emits `IOException` on first read if file is corrupted. Wrap with `.catch { emit(emptyPreferences()) }` if needed; for v1, let it propagate. |
| Concurrent DataStore writes | DataStore handles this internally with a mutex. All `edit` calls are serialized. |

---

## 11. Verification Criteria

1. **Build:** `./gradlew assembleDebug` succeeds
2. **Schema export:** `app/app/schemas/com.ip.dosecue.data.db.AppDatabase/1.json` is generated
3. **No Room compile errors:** KSP processes all entities and DAOs without errors
4. **Hilt graph valid:** No missing binding errors at compile time
5. **Type converter round-trips:** Unit tests pass for all converter methods
6. **DAO tests pass:** Instrumented tests with in-memory database complete successfully

---

## 12. Test Specifications

### 12.1 ConvertersTest (Unit Test)

**File:** `app/app/src/test/java/com/ip/dosecue/data/db/ConvertersTest.kt`

Test cases:
- `fromLocalTimeList` with single time -> correct string
- `fromLocalTimeList` with multiple times -> comma-separated string
- `toLocalTimeList` with valid string -> correct list
- `toLocalTimeList` with empty string -> empty list
- `fromDayOfWeekSet` with multiple days -> comma-separated names
- `toDayOfWeekSet` with empty string -> empty set
- `fromFrequency` and `toFrequency` round-trip for each enum value
- `fromDoseStatus` and `toDoseStatus` round-trip for each enum value
- `fromLocalDate` / `toLocalDate` round-trip
- `fromLocalDateNullable` with null -> null

### 12.2 MedicationDaoInstrumentedTest (Instrumented Test)

**File:** `app/app/src/androidTest/java/com/ip/dosecue/data/db/MedicationDaoInstrumentedTest.kt`

Setup: Create in-memory database with `Room.inMemoryDatabaseBuilder`.

Test cases:
- Insert medication and retrieve by ID -> fields match
- Insert and getAllActive -> returns only active medications
- Update medication name -> getById returns updated name
- Delete medication -> getById returns null
- Insert multiple and getAll -> returns all sorted by name
- observeById emits updated values when medication is updated

### 12.3 DoseLogDaoInstrumentedTest (Instrumented Test)

**File:** `app/app/src/androidTest/java/com/ip/dosecue/data/db/DoseLogDaoInstrumentedTest.kt`

Setup: Create in-memory database. Insert a test medication first (FK constraint).

Test cases:
- Insert dose log and retrieve by ID -> fields match
- getByDate returns only logs for that date
- getByDateRange returns logs within range (inclusive)
- getByMedicationAndDate returns correct subset
- updateStatus changes status and timestamp
- getAdherenceSummary returns correct grouping
- deleteAll removes all logs
- Cascade delete: deleting medication removes its dose logs

---

## 13. Dependency on Other Phases

**Contracts this phase establishes that later phases consume:**

| Contract | Consumed By |
|---|---|
| `Medication` entity and `MedicationRepository` | Phase 2 (CRUD), Phase 3 (alarm scheduling), Phase 4 (dashboard) |
| `DoseLog` entity and `DoseLogRepository` | Phase 3 (logging actions), Phase 4 (dashboard), Phase 5 (history) |
| `Frequency` enum | Phase 2 (medication form), Phase 3 (schedule calculation) |
| `DoseStatus` enum | Phase 3 (notifications), Phase 4 (dashboard), Phase 5 (history) |
| `UserPreferencesRepository` | Phase 2 (onboarding flag), Phase 3 (notification settings), Phase 6 (settings screen) |
| `UserPreferences` data class | Phase 3 (DND, snooze), Phase 6 (settings display) |
| `DatabaseModule` Hilt bindings | All phases using repositories |
| `AdherenceSummary` | Phase 5 (history/adherence calculation) |

**Do not change after this phase without updating dependents:**
- Entity table names (`medications`, `dose_logs`)
- Entity field names (used in `@Query` strings across DAOs)
- Enum values in `Frequency` and `DoseStatus` (stored as strings in DB)
- Repository method signatures
- `PreferenceKeys` key strings (stored on user devices)
- Database name `"dosecue_database"`
