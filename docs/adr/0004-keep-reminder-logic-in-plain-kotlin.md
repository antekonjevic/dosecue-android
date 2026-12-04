# 4. Keep the reminder logic in plain Kotlin

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

Reminders are the core of the app and the riskiest part of it. The first version had three
serious bugs there: reminders stopped after the first day, snooze and follow-up alarms
overwrote each other, and doses during quiet hours were silently dropped.

The logic lived in `BroadcastReceiver`s, which can't be tested without a device or Robolectric.
The three places where a user responds to a dose (the notification buttons, the dashboard and
the dose screen) each updated the status and cancelled alarms slightly differently.

## Decision

- **The rules live in `:core:domain` with no Android types.**
  [`ReminderAlarmHandler`](../../core/domain/src/main/kotlin/com/ip/dosecue/core/domain/reminder/ReminderAlarmHandler.kt)
  decides what happens when an alarm fires (the escalation ladder in
  [`ReminderStage`](../../core/domain/src/main/kotlin/com/ip/dosecue/core/domain/reminder/ReminderStage.kt)).
  [`DoseActions`](../../core/domain/src/main/kotlin/com/ip/dosecue/core/domain/DoseActions.kt)
  handles take, skip and snooze.
- **The domain defines the ports it needs, and `:core:notifications` implements them.** The
  domain declares the interfaces `AlarmScheduler` and `ReminderNotifier`; `AlarmSchedulerImpl`
  wraps AlarmManager, and `NotificationHelper` builds notifications. The domain module doesn't
  depend on the notifications module; the dependency points the other way.
- **Receivers are thin adapters.** They parse the intent (malformed input returns `null` instead
  of crashing) and call the handler on the application scope (see
  [0005](0005-inject-the-clock-and-coroutine-scopes.md)).
- **Every way of responding to a dose goes through `DoseActions`**, so the notification buttons,
  the dashboard and the dose screen behave identically.
- **The timing lives in one place:** `ReminderTiming` (the first reminder at the dose time,
  follow-up after 10 minutes, and recorded as missed 25 minutes after that).

## Consequences

- The whole ladder, including snooze, quiet hours, an already-taken dose and the missed case,
  is covered by fast JVM tests using fakes (`ReminderAlarmHandlerTest`, `DoseActionsTest`).
- The three entry points can't drift apart again.
- Testing happens in three layers. JVM tests prove the logic. Robolectric tests
  (`AlarmSchedulerImplTest`, `NotificationHelperTest`) prove the adapters call Android
  correctly. Actual delivery on a real phone still needs a manual check.
