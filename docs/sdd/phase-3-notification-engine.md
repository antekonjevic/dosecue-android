# Phase 3: Notification and Reminder Engine

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Implement reliable, escalating medication reminders using AlarmManager and system notifications, including boot persistence, snooze handling, DND respect, and notification action buttons (Taken / Skip / Snooze).

**Prerequisites:** Phase 0 (Hilt, manifest), Phase 1 (Room entities, repositories, DataStore), Phase 2 (medication CRUD -- alarms are scheduled when medications are saved).

**Deliverables:**
- `AlarmScheduler` interface and `AlarmSchedulerImpl` for scheduling/canceling exact alarms
- `DoseAlarmReceiver` BroadcastReceiver that fires notifications
- `NotificationActionReceiver` BroadcastReceiver that handles Taken/Skip/Snooze from notification buttons
- `BootCompletedReceiver` that reschedules all alarms on device restart
- `NotificationHelper` for building notifications and managing channels
- Escalation logic (T-5 min, T+5 min, T+30 min)
- DND window checking
- Manifest permissions and receiver declarations
- Integration point in `AddEditMedicationViewModel` to schedule alarms on save

---

## 2. Dependencies and Build Changes

### 2.1 App Module build.gradle.kts

**File:** `app/app/build.gradle.kts`

Add to the `dependencies` block (after DataStore, before Testing):

```kotlin
    // WorkManager (for alarm rescheduling fallback)
    implementation(libs.work.runtime.ktx)
```

### 2.2 Manifest Additions

**File:** `app/app/src/main/AndroidManifest.xml`

Add permissions inside `<manifest>` before `<application>`:

```xml
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.USE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <uses-permission android:name="android.permission.VIBRATE" />
    <uses-permission android:name="android.permission.WAKE_LOCK" />
```

Add receivers inside `<application>`, after the `<activity>`:

```xml
        <receiver
            android:name=".service.alarm.DoseAlarmReceiver"
            android:exported="false" />

        <receiver
            android:name=".service.notification.NotificationActionReceiver"
            android:exported="false" />

        <receiver
            android:name=".service.alarm.BootCompletedReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
            </intent-filter>
        </receiver>
```

---

## 3. File Manifest

All source files under `app/app/src/main/java/com/ip/dosecue/`.

| File Path | Action | Purpose |
|---|---|---|
| `service/notification/NotificationHelper.kt` | CREATE | Creates notification channel, builds notifications with action buttons |
| `service/alarm/AlarmScheduler.kt` | CREATE | Interface for alarm scheduling operations |
| `service/alarm/AlarmSchedulerImpl.kt` | CREATE | Implementation using AlarmManager |
| `service/alarm/DoseAlarmReceiver.kt` | CREATE | BroadcastReceiver that fires when scheduled alarm triggers |
| `service/notification/NotificationActionReceiver.kt` | CREATE | BroadcastReceiver for notification button actions |
| `service/alarm/BootCompletedReceiver.kt` | CREATE | BroadcastReceiver for BOOT_COMPLETED, reschedules all alarms |
| `service/alarm/AlarmConstants.kt` | CREATE | Constants for intent extras, request code calculation |
| `di/AlarmModule.kt` | CREATE | Hilt module providing AlarmScheduler binding |
| `util/DndHelper.kt` | CREATE | Utility to check if current time is within DND window |
| `util/DoseScheduleCalculator.kt` | CREATE | Calculates next dose times for a medication |
| `ui/medication/AddEditMedicationViewModel.kt` | MODIFY | Add alarm scheduling after save |

---

## 4. Data Contracts

### 4.1 AlarmConstants

**File:** `service/alarm/AlarmConstants.kt`

```kotlin
package com.ip.dosecue.service.alarm

object AlarmConstants {
    const val EXTRA_MEDICATION_ID = "extra_medication_id"
    const val EXTRA_MEDICATION_NAME = "extra_medication_name"
    const val EXTRA_DOSAGE = "extra_dosage"
    const val EXTRA_SCHEDULED_TIME_EPOCH = "extra_scheduled_time_epoch"
    const val EXTRA_ESCALATION_LEVEL = "extra_escalation_level"

    const val ACTION_DOSE_TAKEN = "com.ip.dosecue.ACTION_DOSE_TAKEN"
    const val ACTION_DOSE_SKIPPED = "com.ip.dosecue.ACTION_DOSE_SKIPPED"
    const val ACTION_DOSE_SNOOZED = "com.ip.dosecue.ACTION_DOSE_SNOOZED"

    // Escalation levels
    const val ESCALATION_FIRST = 0    // T-5 min: normal notification
    const val ESCALATION_SECOND = 1   // T+5 min: repeat notification
    const val ESCALATION_BADGE = 2    // T+30 min: silent badge only

    // Timing
    const val FIRST_REMINDER_OFFSET_MINUTES = -5L
    const val SECOND_REMINDER_DELAY_MINUTES = 10L  // 5 min after scheduled time
    const val BADGE_REMINDER_DELAY_MINUTES = 35L   // 30 min after scheduled time

    /**
     * Generates a unique request code for a PendingIntent.
     * Formula: medicationId * 1000 + timeIndex * 10 + escalationLevel
     */
    fun requestCode(medicationId: Long, timeIndex: Int, escalationLevel: Int): Int {
        return (medicationId.toInt() * 1000) + (timeIndex * 10) + escalationLevel
    }

    /**
     * Generates notification ID from medication ID and scheduled time.
     * Used to update/cancel specific notifications.
     */
    fun notificationId(medicationId: Long, scheduledTimeEpoch: Long): Int {
        return (medicationId * 31 + scheduledTimeEpoch).toInt()
    }
}
```

---

## 5. Architecture and Flow Diagrams

### 5.1 Alarm Scheduling Flow (On Medication Save)

```mermaid
sequenceDiagram
    participant User
    participant VM as AddEditMedicationVM
    participant Repo as MedicationRepository
    participant Scheduler as AlarmScheduler
    participant AM as AlarmManager

    User->>VM: Save medication
    VM->>Repo: insert/update medication
    Repo-->>VM: medication ID
    VM->>Scheduler: scheduleAlarmsForMedication(medication)
    Scheduler->>Scheduler: calculateNextDoseTimes()
    loop For each dose time
        Scheduler->>AM: setExactAndAllowWhileIdle(triggerTime, PendingIntent)
    end
```

### 5.2 Alarm Firing and Notification Flow

```mermaid
sequenceDiagram
    participant AM as AlarmManager
    participant Receiver as DoseAlarmReceiver
    participant Helper as NotificationHelper
    participant LogRepo as DoseLogRepository
    participant Scheduler as AlarmScheduler

    AM->>Receiver: onReceive(intent)
    Receiver->>Receiver: Extract medication info from intent extras
    Receiver->>Receiver: Check DND window
    alt DND Active
        Receiver->>Receiver: Skip notification, schedule for DND end
    else DND Inactive
        Receiver->>LogRepo: Create PENDING DoseLog (if not exists)
        Receiver->>Helper: buildNotification(medication, escalationLevel)
        Helper-->>Receiver: Notification with Taken/Skip/Snooze actions
        Receiver->>Receiver: NotificationManager.notify()
        alt escalationLevel == FIRST
            Receiver->>Scheduler: scheduleEscalation(SECOND, +10min)
        else escalationLevel == SECOND
            Receiver->>Scheduler: scheduleEscalation(BADGE, +25min)
        end
    end
```

### 5.3 Notification Action Flow

```mermaid
sequenceDiagram
    participant User
    participant NR as NotificationActionReceiver
    participant LogRepo as DoseLogRepository
    participant Scheduler as AlarmScheduler
    participant NM as NotificationManager

    User->>NR: Tap "Taken" / "Skip" / "Snooze"
    NR->>NR: Extract medication info from intent
    alt Action == TAKEN
        NR->>LogRepo: updateStatus(id, TAKEN, timestamp)
        NR->>Scheduler: cancelEscalations(medicationId, scheduledTimeEpoch)
        NR->>NM: cancel(notificationId)
    else Action == SKIPPED
        NR->>LogRepo: updateStatus(id, SKIPPED, timestamp)
        NR->>Scheduler: cancelEscalations(medicationId, scheduledTimeEpoch)
        NR->>NM: cancel(notificationId)
    else Action == SNOOZED
        NR->>LogRepo: updateStatus(id, SNOOZED, timestamp)
        NR->>Scheduler: scheduleSnooze(medicationId, scheduledTimeEpoch, snoozeDuration)
        NR->>NM: cancel(notificationId)
    end
```

### 5.4 Boot Rescheduling Flow

```mermaid
sequenceDiagram
    participant System as Android System
    participant BR as BootCompletedReceiver
    participant Repo as MedicationRepository
    participant Scheduler as AlarmScheduler

    System->>BR: BOOT_COMPLETED
    BR->>Repo: getAllActive() (one-shot)
    loop For each active medication
        BR->>Scheduler: scheduleAlarmsForMedication(medication)
    end
```

---

## 6. Detailed Component Specifications

### 6.1 AlarmScheduler Interface

**File:** `service/alarm/AlarmScheduler.kt`

```kotlin
package com.ip.dosecue.service.alarm

import com.ip.dosecue.data.db.Medication

interface AlarmScheduler {
    fun scheduleAlarmsForMedication(medication: Medication)
    fun cancelAlarmsForMedication(medicationId: Long, timeCount: Int)
    fun scheduleEscalation(
        medicationId: Long,
        medicationName: String,
        dosage: String,
        scheduledTimeEpoch: Long,
        escalationLevel: Int,
        delayMinutes: Long,
    )
    fun scheduleSnooze(
        medicationId: Long,
        medicationName: String,
        dosage: String,
        scheduledTimeEpoch: Long,
        snoozeDurationMinutes: Int,
    )
    fun cancelEscalations(medicationId: Long, scheduledTimeEpoch: Long)
    fun scheduleAllActiveAlarms()
}
```

### 6.2 AlarmSchedulerImpl

**File:** `service/alarm/AlarmSchedulerImpl.kt`

```kotlin
package com.ip.dosecue.service.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ip.dosecue.data.db.Medication
import com.ip.dosecue.data.repository.MedicationRepository
import com.ip.dosecue.util.DoseScheduleCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

class AlarmSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val medicationRepository: MedicationRepository,
) : AlarmScheduler {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun scheduleAlarmsForMedication(medication: Medication) {
        // Cancel existing alarms for this medication first
        cancelAlarmsForMedication(medication.id, medication.times.size)

        val today = LocalDate.now()
        val now = ZonedDateTime.now()

        medication.times.forEachIndexed { timeIndex, time ->
            // Calculate next trigger time
            val nextTrigger = DoseScheduleCalculator.calculateNextTriggerTime(
                medication = medication,
                time = time,
                fromDate = today,
            ) ?: return@forEachIndexed // no more scheduled doses

            // Apply the first-reminder offset (T - 5 min)
            val triggerZdt = nextTrigger
                .atZone(ZoneId.systemDefault())
                .plusMinutes(AlarmConstants.FIRST_REMINDER_OFFSET_MINUTES)

            // Only schedule if trigger time is in the future
            if (triggerZdt.isAfter(now)) {
                val triggerMillis = triggerZdt.toInstant().toEpochMilli()
                val scheduledTimeEpoch = nextTrigger
                    .atZone(ZoneId.systemDefault())
                    .toInstant().toEpochMilli()

                val pendingIntent = createAlarmPendingIntent(
                    medicationId = medication.id,
                    medicationName = medication.name,
                    dosage = medication.dosage,
                    scheduledTimeEpoch = scheduledTimeEpoch,
                    escalationLevel = AlarmConstants.ESCALATION_FIRST,
                    requestCode = AlarmConstants.requestCode(
                        medication.id, timeIndex, AlarmConstants.ESCALATION_FIRST
                    ),
                )

                scheduleExact(triggerMillis, pendingIntent)
            }
        }
    }

    override fun cancelAlarmsForMedication(medicationId: Long, timeCount: Int) {
        for (timeIndex in 0 until timeCount) {
            for (level in 0..2) {
                val requestCode = AlarmConstants.requestCode(medicationId, timeIndex, level)
                val pendingIntent = createCancelPendingIntent(requestCode)
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    override fun scheduleEscalation(
        medicationId: Long,
        medicationName: String,
        dosage: String,
        scheduledTimeEpoch: Long,
        escalationLevel: Int,
        delayMinutes: Long,
    ) {
        val triggerMillis = System.currentTimeMillis() + (delayMinutes * 60_000)
        // Use timeIndex 0 for escalation (simplified; unique enough with escalation level)
        val requestCode = AlarmConstants.requestCode(medicationId, 0, escalationLevel)

        val pendingIntent = createAlarmPendingIntent(
            medicationId = medicationId,
            medicationName = medicationName,
            dosage = dosage,
            scheduledTimeEpoch = scheduledTimeEpoch,
            escalationLevel = escalationLevel,
            requestCode = requestCode,
        )

        scheduleExact(triggerMillis, pendingIntent)
    }

    override fun scheduleSnooze(
        medicationId: Long,
        medicationName: String,
        dosage: String,
        scheduledTimeEpoch: Long,
        snoozeDurationMinutes: Int,
    ) {
        val triggerMillis = System.currentTimeMillis() + (snoozeDurationMinutes * 60_000L)
        // Snooze uses ESCALATION_FIRST so the notification looks like a fresh reminder
        val requestCode = AlarmConstants.requestCode(medicationId, 0, AlarmConstants.ESCALATION_FIRST)

        val pendingIntent = createAlarmPendingIntent(
            medicationId = medicationId,
            medicationName = medicationName,
            dosage = dosage,
            scheduledTimeEpoch = scheduledTimeEpoch,
            escalationLevel = AlarmConstants.ESCALATION_FIRST,
            requestCode = requestCode,
        )

        scheduleExact(triggerMillis, pendingIntent)
    }

    override fun cancelEscalations(medicationId: Long, scheduledTimeEpoch: Long) {
        for (level in AlarmConstants.ESCALATION_SECOND..AlarmConstants.ESCALATION_BADGE) {
            val requestCode = AlarmConstants.requestCode(medicationId, 0, level)
            val pendingIntent = createCancelPendingIntent(requestCode)
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    override fun scheduleAllActiveAlarms() {
        // Called from BootCompletedReceiver; must run blocking since receiver has limited time
        val medications = runBlocking {
            medicationRepository.getAllActive().first()
        }
        medications.forEach { medication ->
            scheduleAlarmsForMedication(medication)
        }
    }

    private fun scheduleExact(triggerMillis: Long, pendingIntent: PendingIntent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent
                )
            } else {
                // Fallback: inexact alarm (up to ~10 min delay)
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent
            )
        }
    }

    private fun createAlarmPendingIntent(
        medicationId: Long,
        medicationName: String,
        dosage: String,
        scheduledTimeEpoch: Long,
        escalationLevel: Int,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, DoseAlarmReceiver::class.java).apply {
            putExtra(AlarmConstants.EXTRA_MEDICATION_ID, medicationId)
            putExtra(AlarmConstants.EXTRA_MEDICATION_NAME, medicationName)
            putExtra(AlarmConstants.EXTRA_DOSAGE, dosage)
            putExtra(AlarmConstants.EXTRA_SCHEDULED_TIME_EPOCH, scheduledTimeEpoch)
            putExtra(AlarmConstants.EXTRA_ESCALATION_LEVEL, escalationLevel)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createCancelPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, DoseAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
```

**Key implementation notes:**
- `RTC_WAKEUP`: Wakes the device to fire the alarm. Essential for medication reminders.
- `FLAG_IMMUTABLE`: Required on API 31+ for all PendingIntents.
- `FLAG_UPDATE_CURRENT`: Ensures the latest extras are delivered if the alarm is rescheduled.
- `canScheduleExactAlarms()`: API 31+ check. If the user hasn't granted exact alarm permission, falls back to inexact alarms.
- `scheduleAllActiveAlarms()` uses `runBlocking` because it's called from a `BroadcastReceiver.onReceive()` which has limited execution time and runs on the main thread. The `first()` call resolves immediately from the Room query.

### 6.3 DoseScheduleCalculator

**File:** `util/DoseScheduleCalculator.kt`

```kotlin
package com.ip.dosecue.util

import com.ip.dosecue.data.db.Medication
import com.ip.dosecue.data.model.Frequency
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

object DoseScheduleCalculator {

    /**
     * Calculates the next LocalDateTime when this medication should be taken,
     * for the given [time] slot, starting from [fromDate].
     * Returns null if the medication has ended or no applicable date is found within 30 days.
     */
    fun calculateNextTriggerTime(
        medication: Medication,
        time: LocalTime,
        fromDate: LocalDate,
    ): LocalDateTime? {
        val now = LocalDateTime.now()

        for (dayOffset in 0L..30L) {
            val candidateDate = fromDate.plusDays(dayOffset)

            // Check end date
            if (medication.endDate != null && candidateDate.isAfter(medication.endDate)) {
                return null
            }

            // Check if this date is applicable for the frequency
            if (!isDateApplicable(medication, candidateDate)) continue

            val candidateDateTime = LocalDateTime.of(candidateDate, time)

            // Must be in the future
            if (candidateDateTime.isAfter(now)) {
                return candidateDateTime
            }
        }

        return null
    }

    /**
     * Returns true if the given date is a valid dose day for this medication.
     */
    fun isDateApplicable(medication: Medication, date: LocalDate): Boolean {
        // Must be on or after start date
        if (date.isBefore(medication.startDate)) return false

        return when (medication.frequency) {
            Frequency.DAILY, Frequency.TWICE_DAILY -> true
            Frequency.EVERY_OTHER_DAY -> {
                val daysBetween = ChronoUnit.DAYS.between(medication.startDate, date)
                daysBetween % 2 == 0L
            }
            Frequency.WEEKLY -> {
                medication.daysOfWeek.contains(date.dayOfWeek)
            }
            Frequency.CUSTOM -> {
                medication.daysOfWeek.isEmpty() || medication.daysOfWeek.contains(date.dayOfWeek)
            }
        }
    }

    /**
     * Returns all dose times for a specific date.
     * Empty list if the date is not applicable.
     */
    fun getDoseTimesForDate(medication: Medication, date: LocalDate): List<LocalTime> {
        if (!isDateApplicable(medication, date)) return emptyList()
        if (medication.endDate != null && date.isAfter(medication.endDate)) return emptyList()
        return medication.times
    }
}
```

### 6.4 DndHelper

**File:** `util/DndHelper.kt`

```kotlin
package com.ip.dosecue.util

import com.ip.dosecue.data.preferences.UserPreferences
import java.time.LocalTime

object DndHelper {

    /**
     * Returns true if the given time falls within the DND window.
     * Handles overnight windows (e.g., 22:00 - 07:00).
     */
    fun isInDndWindow(currentTime: LocalTime, preferences: UserPreferences): Boolean {
        val dndStart = LocalTime.of(preferences.dndStartHour, preferences.dndStartMinute)
        val dndEnd = LocalTime.of(preferences.dndEndHour, preferences.dndEndMinute)

        return if (dndStart.isBefore(dndEnd)) {
            // Same-day window (e.g., 13:00 - 15:00)
            !currentTime.isBefore(dndStart) && currentTime.isBefore(dndEnd)
        } else {
            // Overnight window (e.g., 22:00 - 07:00)
            !currentTime.isBefore(dndStart) || currentTime.isBefore(dndEnd)
        }
    }
}
```

### 6.5 NotificationHelper

**File:** `service/notification/NotificationHelper.kt`

```kotlin
package com.ip.dosecue.service.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.ip.dosecue.R
import com.ip.dosecue.service.alarm.AlarmConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    companion object {
        const val CHANNEL_ID = "medication_reminders"
        const val CHANNEL_NAME = "Medication Reminders"
    }

    private val notificationManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Reminders to take your medications"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun buildNotification(
        medicationId: Long,
        medicationName: String,
        dosage: String,
        scheduledTimeEpoch: Long,
        escalationLevel: Int,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
    ): android.app.Notification {
        val notificationId = AlarmConstants.notificationId(medicationId, scheduledTimeEpoch)

        // Content intent: opens MedicationActionScreen via deep link
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("dosecue://dose/$medicationId/$scheduledTimeEpoch")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Action: Taken
        val takenIntent = createActionPendingIntent(
            action = AlarmConstants.ACTION_DOSE_TAKEN,
            medicationId = medicationId,
            medicationName = medicationName,
            dosage = dosage,
            scheduledTimeEpoch = scheduledTimeEpoch,
            requestCode = notificationId * 10 + 1,
        )

        // Action: Skip
        val skipIntent = createActionPendingIntent(
            action = AlarmConstants.ACTION_DOSE_SKIPPED,
            medicationId = medicationId,
            medicationName = medicationName,
            dosage = dosage,
            scheduledTimeEpoch = scheduledTimeEpoch,
            requestCode = notificationId * 10 + 2,
        )

        // Action: Snooze
        val snoozeIntent = createActionPendingIntent(
            action = AlarmConstants.ACTION_DOSE_SNOOZED,
            medicationId = medicationId,
            medicationName = medicationName,
            dosage = dosage,
            scheduledTimeEpoch = scheduledTimeEpoch,
            requestCode = notificationId * 10 + 3,
        )

        val isSilent = escalationLevel == AlarmConstants.ESCALATION_BADGE

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground) // Replace with proper icon in Phase 7
            .setContentTitle("$medicationName $dosage")
            .setContentText(if (isSilent) "Missed dose reminder" else "Time to take your medication")
            .setPriority(
                if (isSilent) NotificationCompat.PRIORITY_LOW
                else NotificationCompat.PRIORITY_HIGH
            )
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(contentIntent)
            .setAutoCancel(true)

        if (!isSilent) {
            builder
                .addAction(0, "Taken", takenIntent)
                .addAction(0, "Skip", skipIntent)
                .addAction(0, "Snooze", snoozeIntent)

            if (!soundEnabled) {
                builder.setSilent(true)
            }
            if (vibrationEnabled) {
                builder.setVibrate(longArrayOf(0, 500, 200, 500))
            }
        } else {
            builder.setSilent(true)
        }

        return builder.build()
    }

    fun notify(notificationId: Int, notification: android.app.Notification) {
        notificationManager.notify(notificationId, notification)
    }

    fun cancel(notificationId: Int) {
        notificationManager.cancel(notificationId)
    }

    private fun createActionPendingIntent(
        action: String,
        medicationId: Long,
        medicationName: String,
        dosage: String,
        scheduledTimeEpoch: Long,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmConstants.EXTRA_MEDICATION_ID, medicationId)
            putExtra(AlarmConstants.EXTRA_MEDICATION_NAME, medicationName)
            putExtra(AlarmConstants.EXTRA_DOSAGE, dosage)
            putExtra(AlarmConstants.EXTRA_SCHEDULED_TIME_EPOCH, scheduledTimeEpoch)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
```

### 6.6 DoseAlarmReceiver

**File:** `service/alarm/DoseAlarmReceiver.kt`

```kotlin
package com.ip.dosecue.service.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ip.dosecue.data.db.DoseLog
import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.data.preferences.UserPreferencesRepository
import com.ip.dosecue.data.repository.DoseLogRepository
import com.ip.dosecue.service.notification.NotificationHelper
import com.ip.dosecue.util.DndHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

@AndroidEntryPoint
class DoseAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var doseLogRepository: DoseLogRepository
    @Inject lateinit var userPreferencesRepository: UserPreferencesRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val medicationId = intent.getLongExtra(AlarmConstants.EXTRA_MEDICATION_ID, -1)
        val medicationName = intent.getStringExtra(AlarmConstants.EXTRA_MEDICATION_NAME) ?: return
        val dosage = intent.getStringExtra(AlarmConstants.EXTRA_DOSAGE) ?: return
        val scheduledTimeEpoch = intent.getLongExtra(AlarmConstants.EXTRA_SCHEDULED_TIME_EPOCH, -1)
        val escalationLevel = intent.getIntExtra(AlarmConstants.EXTRA_ESCALATION_LEVEL, 0)

        if (medicationId == -1L || scheduledTimeEpoch == -1L) return

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val preferences = userPreferencesRepository.userPreferences.first()

                // Check DND
                val currentTime = LocalTime.now()
                if (DndHelper.isInDndWindow(currentTime, preferences)) {
                    // Skip this notification; the escalation chain will handle it after DND ends
                    return@launch
                }

                // Create PENDING dose log if one doesn't exist for this medication+date+time
                val scheduledInstant = Instant.ofEpochMilli(scheduledTimeEpoch)
                val scheduledZdt = scheduledInstant.atZone(ZoneId.systemDefault())
                val scheduledDate = scheduledZdt.toLocalDate()
                val scheduledTime = scheduledZdt.toLocalTime()

                val existingLog = doseLogRepository.getByMedicationDateAndTime(
                    medicationId, scheduledDate, scheduledTime.toString()
                )

                if (existingLog == null) {
                    doseLogRepository.insert(
                        DoseLog(
                            medicationId = medicationId,
                            scheduledDate = scheduledDate,
                            scheduledTime = scheduledTime,
                            status = DoseStatus.PENDING,
                            actionTimestamp = null,
                        )
                    )
                } else if (existingLog.status == DoseStatus.TAKEN || existingLog.status == DoseStatus.SKIPPED) {
                    // Already resolved; do not notify
                    return@launch
                }

                // Build and show notification
                val notification = notificationHelper.buildNotification(
                    medicationId = medicationId,
                    medicationName = medicationName,
                    dosage = dosage,
                    scheduledTimeEpoch = scheduledTimeEpoch,
                    escalationLevel = escalationLevel,
                    soundEnabled = preferences.soundEnabled,
                    vibrationEnabled = preferences.vibrationEnabled,
                )

                val notificationId = AlarmConstants.notificationId(medicationId, scheduledTimeEpoch)
                notificationHelper.notify(notificationId, notification)

                // Schedule escalation
                when (escalationLevel) {
                    AlarmConstants.ESCALATION_FIRST -> {
                        alarmScheduler.scheduleEscalation(
                            medicationId = medicationId,
                            medicationName = medicationName,
                            dosage = dosage,
                            scheduledTimeEpoch = scheduledTimeEpoch,
                            escalationLevel = AlarmConstants.ESCALATION_SECOND,
                            delayMinutes = AlarmConstants.SECOND_REMINDER_DELAY_MINUTES,
                        )
                    }
                    AlarmConstants.ESCALATION_SECOND -> {
                        alarmScheduler.scheduleEscalation(
                            medicationId = medicationId,
                            medicationName = medicationName,
                            dosage = dosage,
                            scheduledTimeEpoch = scheduledTimeEpoch,
                            escalationLevel = AlarmConstants.ESCALATION_BADGE,
                            delayMinutes = AlarmConstants.BADGE_REMINDER_DELAY_MINUTES -
                                AlarmConstants.SECOND_REMINDER_DELAY_MINUTES,
                        )
                    }
                    AlarmConstants.ESCALATION_BADGE -> {
                        // Final escalation; mark as MISSED if still PENDING/SNOOZED
                        val currentLog = doseLogRepository.getByMedicationDateAndTime(
                            medicationId, scheduledDate, scheduledTime.toString()
                        )
                        if (currentLog != null &&
                            (currentLog.status == DoseStatus.PENDING || currentLog.status == DoseStatus.SNOOZED)
                        ) {
                            doseLogRepository.updateStatus(
                                currentLog.id,
                                DoseStatus.MISSED,
                                System.currentTimeMillis(),
                            )
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
```

### 6.7 NotificationActionReceiver

**File:** `service/notification/NotificationActionReceiver.kt`

```kotlin
package com.ip.dosecue.service.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ip.dosecue.data.model.DoseStatus
import com.ip.dosecue.data.preferences.UserPreferencesRepository
import com.ip.dosecue.data.repository.DoseLogRepository
import com.ip.dosecue.service.alarm.AlarmConstants
import com.ip.dosecue.service.alarm.AlarmScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var doseLogRepository: DoseLogRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var userPreferencesRepository: UserPreferencesRepository

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val medicationId = intent.getLongExtra(AlarmConstants.EXTRA_MEDICATION_ID, -1)
        val medicationName = intent.getStringExtra(AlarmConstants.EXTRA_MEDICATION_NAME) ?: return
        val dosage = intent.getStringExtra(AlarmConstants.EXTRA_DOSAGE) ?: return
        val scheduledTimeEpoch = intent.getLongExtra(AlarmConstants.EXTRA_SCHEDULED_TIME_EPOCH, -1)

        if (medicationId == -1L || scheduledTimeEpoch == -1L) return

        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val scheduledInstant = Instant.ofEpochMilli(scheduledTimeEpoch)
                val scheduledZdt = scheduledInstant.atZone(ZoneId.systemDefault())
                val scheduledDate = scheduledZdt.toLocalDate()
                val scheduledTime = scheduledZdt.toLocalTime()

                val doseLog = doseLogRepository.getByMedicationDateAndTime(
                    medicationId, scheduledDate, scheduledTime.toString()
                ) ?: return@launch

                val now = System.currentTimeMillis()
                val notificationId = AlarmConstants.notificationId(medicationId, scheduledTimeEpoch)

                when (action) {
                    AlarmConstants.ACTION_DOSE_TAKEN -> {
                        doseLogRepository.updateStatus(doseLog.id, DoseStatus.TAKEN, now)
                        alarmScheduler.cancelEscalations(medicationId, scheduledTimeEpoch)
                        notificationHelper.cancel(notificationId)
                    }
                    AlarmConstants.ACTION_DOSE_SKIPPED -> {
                        doseLogRepository.updateStatus(doseLog.id, DoseStatus.SKIPPED, now)
                        alarmScheduler.cancelEscalations(medicationId, scheduledTimeEpoch)
                        notificationHelper.cancel(notificationId)
                    }
                    AlarmConstants.ACTION_DOSE_SNOOZED -> {
                        doseLogRepository.updateStatus(doseLog.id, DoseStatus.SNOOZED, now)
                        notificationHelper.cancel(notificationId)
                        val preferences = userPreferencesRepository.userPreferences.first()
                        alarmScheduler.scheduleSnooze(
                            medicationId = medicationId,
                            medicationName = medicationName,
                            dosage = dosage,
                            scheduledTimeEpoch = scheduledTimeEpoch,
                            snoozeDurationMinutes = preferences.snoozeDurationMinutes,
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
```

### 6.8 BootCompletedReceiver

**File:** `service/alarm/BootCompletedReceiver.kt`

```kotlin
package com.ip.dosecue.service.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class BootCompletedReceiver : BroadcastReceiver() {

    @Inject lateinit var alarmScheduler: AlarmScheduler

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            alarmScheduler.scheduleAllActiveAlarms()
        }
    }
}
```

### 6.9 AlarmModule (Hilt)

**File:** `di/AlarmModule.kt`

```kotlin
package com.ip.dosecue.di

import com.ip.dosecue.service.alarm.AlarmScheduler
import com.ip.dosecue.service.alarm.AlarmSchedulerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AlarmModule {

    @Binds
    @Singleton
    abstract fun bindAlarmScheduler(impl: AlarmSchedulerImpl): AlarmScheduler
}
```

### 6.10 Integration with AddEditMedicationViewModel

**File:** `ui/medication/AddEditMedicationViewModel.kt` (MODIFY)

Add `AlarmScheduler` as a dependency and call it after save:

```kotlin
@HiltViewModel
class AddEditMedicationViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val alarmScheduler: AlarmScheduler, // NEW
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    // ... existing code ...

    private fun save() {
        if (!validate()) return

        val state = _uiState.value
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val medication = Medication(
                id = if (state.isEditing) medicationId else 0,
                name = state.name.trim(),
                dosage = state.dosage.trim(),
                frequency = state.frequency,
                times = state.times,
                daysOfWeek = state.daysOfWeek,
                startDate = LocalDate.now(),
                endDate = if (state.hasEndDate) state.endDate else null,
                notes = state.notes.trim(),
            )

            val savedMedication = if (state.isEditing) {
                medicationRepository.update(medication)
                medication
            } else {
                val id = medicationRepository.insert(medication)
                userPreferencesRepository.setOnboardingComplete()
                medication.copy(id = id)
            }

            // Schedule alarms for this medication
            alarmScheduler.scheduleAlarmsForMedication(savedMedication)

            _uiState.update { it.copy(isSaving = false, savedSuccessfully = true) }
        }
    }
}
```

Also add alarm cancellation when deleting from `MedicationListViewModel`:

```kotlin
@HiltViewModel
class MedicationListViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val alarmScheduler: AlarmScheduler, // NEW
) : ViewModel() {
    // ... existing code ...

    fun deleteMedication(medication: Medication) {
        viewModelScope.launch {
            alarmScheduler.cancelAlarmsForMedication(medication.id, medication.times.size)
            medicationRepository.delete(medication)
        }
    }
}
```

---

## 7. Permission Handling

### 7.1 Runtime Permission Request (POST_NOTIFICATIONS)

On API 33+ (Android 13), `POST_NOTIFICATIONS` is a runtime permission. The app should request it when the user first adds a medication or during onboarding.

Add permission request in `MainActivity.kt` or in the `OnboardingScreen`:

```kotlin
// In DoseCueNavGraph, after navigation setup:
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not; app works either way */ }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
}
```

### 7.2 Exact Alarm Permission (SCHEDULE_EXACT_ALARM)

On API 31+, check `AlarmManager.canScheduleExactAlarms()`. If not granted, the app falls back to inexact alarms (handled in `AlarmSchedulerImpl.scheduleExact()`). Optionally show a dialog directing users to Settings:

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    if (!alarmManager.canScheduleExactAlarms()) {
        // Show dialog explaining why exact alarms improve reliability
        // Intent: Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
    }
}
```

This dialog can be shown from the Settings screen (Phase 6) as a non-blocking suggestion.

---

## 8. Error Handling and Edge Cases

| Scenario | Handling |
|---|---|
| Exact alarms not permitted (API 31+) | Falls back to `setAndAllowWhileIdle()` which may delay up to ~10 min |
| Notification permission denied (API 33+) | Alarms fire but notifications are not shown. App continues to work; dose logs are still created. |
| Device in Doze mode | `setExactAndAllowWhileIdle()` is designed to work during Doze. Should fire within a few seconds of scheduled time. |
| App force-stopped | All alarms are canceled by the system. They are NOT rescheduled until the user opens the app or the device reboots. This is an Android limitation. |
| Multiple medications at the same time | Each medication gets its own alarm and notification. Notifications stack in the notification shade. |
| DND active when alarm fires | Notification is suppressed. Escalation chain continues. The next escalation fires after DND ends (or if still in DND, is also suppressed). |
| Dose already taken when escalation fires | `DoseAlarmReceiver` checks the DoseLog status. If TAKEN or SKIPPED, it returns early without showing a notification. |
| Snooze followed by another snooze | Each snooze creates a new alarm. The dose log stays in SNOOZED status until finally TAKEN, SKIPPED, or escalated to MISSED. |
| Clock change (timezone, DST) | Alarms are set using absolute epoch millis (`RTC_WAKEUP`), so they fire at the correct wall-clock time. On timezone change, `scheduleAllActiveAlarms()` should be called (can be added as a receiver for `ACTION_TIMEZONE_CHANGED` in Phase 7). |

---

## 9. Verification Criteria

1. **Build:** `./gradlew assembleDebug` succeeds with all new receivers and permissions
2. **Notification channel:** Channel "Medication Reminders" appears in app notification settings
3. **Alarm scheduling:** After saving a medication with time 5 minutes from now, a notification appears approximately on time
4. **Notification actions:** Tapping "Taken" dismisses notification and logs TAKEN status. Same for "Skip" and "Snooze".
5. **Deep link:** Tapping the notification body opens the MedicationAction placeholder screen
6. **Escalation:** If first notification is ignored, a second notification appears ~10 min later
7. **Boot persistence:** After reboot, alarms resume and fire at scheduled times
8. **DND:** Notifications are suppressed during configured DND window

---

## 10. Dependency on Other Phases

**Contracts this phase establishes that later phases consume:**

| Contract | Consumed By |
|---|---|
| `AlarmScheduler` interface | Phase 6 (reschedule on timezone change) |
| `NotificationHelper` | Phase 7 (update notification icon) |
| `DoseScheduleCalculator` | Phase 4 (dashboard uses it to determine today's scheduled doses) |
| `DndHelper` | Phase 6 (settings screen shows DND status) |
| Notification deep link `dosecue://dose/{medicationId}/{scheduledTimeEpoch}` | Phase 4 (MedicationActionScreen handles this deep link) |

**Do not change after this phase without updating dependents:**
- `AlarmConstants` action strings and extra keys
- Deep link URI pattern
- `AlarmScheduler` interface methods
- `DoseScheduleCalculator` public methods
