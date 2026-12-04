# 3. Schedule reminders with exact alarms the user can grant

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

A dose reminder is only useful at the minute the dose is due, including when the phone is idle
(Doze) and after a reboot. Android offers two mechanisms:

- **WorkManager** runs deferrable work reliably, but doesn't promise *when*: an 08:00 reminder
  can arrive at 08:20. The original design declared it as a dependency, though the reminders
  never used it.
- **AlarmManager exact alarms** (`setExactAndAllowWhileIdle`) fire on time even in Doze, but
  since Android 12 they need exact-alarm access:
  - `USE_EXACT_ALARM` is granted automatically, but Google Play only allows it for apps whose
    core function is an alarm clock or a calendar.
  - `SCHEDULE_EXACT_ALARM` is granted by the user under *Alarms & reminders* in system settings.
    On Android 14 and later it is off by default for new installs.

Alarms also don't survive a reboot or a force-stop, and they aren't part of a backup restore.
The first version also had alarms overwriting each other, because each alarm was identified by
a hand-built integer request code, and those collided.

## Decision

- Use AlarmManager. With exact-alarm access, alarms are set with `setExactAndAllowWhileIdle`;
  without it, with `setAndAllowWhileIdle` (inexact). Only `SCHEDULE_EXACT_ALARM` is declared
  ([manifest](../../core/notifications/src/main/AndroidManifest.xml)).
- When access is off, a banner on the dashboard and in settings explains that reminders may be
  late, and links to the system setting. When access changes, everything is rescheduled, so
  alarms become exact as soon as the user grants it.
- Each alarm is identified by its intent's data URI, `dosecue://alarm/{medication}/{time
  slot}/{stage}` (`ReminderIntents.alarmKey` in
  [ReminderIntents.kt](../../core/notifications/src/main/kotlin/com/ip/dosecue/core/notifications/alarm/ReminderIntents.kt)).
  Every combination gets its own alarm, with no request-code arithmetic.
- The database is the source of truth, and alarms are derived from it:
  - [`RescheduleAlarmsReceiver`](../../core/notifications/src/main/kotlin/com/ip/dosecue/core/notifications/alarm/RescheduleAlarmsReceiver.kt)
    rebuilds them after a reboot, an app update, a time or timezone change, and a change in
    exact-alarm access.
  - Every app start runs `ensureAllScheduled()`, which only fills gaps, so it repairs alarms
    lost to a force-stop or a restore without firing anything twice.
- Only the next occurrence of each time slot is scheduled. When it fires, it schedules the one
  after it before doing anything else (see [0004](0004-keep-reminder-logic-in-plain-kotlin.md)).

## Consequences

- Reminders are on time when the user grants access, and when they don't, the app says so.
- The app avoids the Play policy question that `USE_EXACT_ALARM` would raise.
- Without the grant, reminders can be several minutes late, because Android batches inexact
  alarms. The banner explains this but can't fix it.
- Alarms must be kept in step with the database. Every code path that changes a medication or
  resolves a dose has to update them; the repair on app start is the safety net.
- Robolectric tests check what AlarmManager receives (exactness, trigger time, identity), but
  real delivery under Doze can only be checked on a device.
