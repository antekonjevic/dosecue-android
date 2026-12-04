# Original design documents (historical)

These are the software design documents (SDDs) DoseCue was first built from, one for each
implementation phase. They're kept because they show how the app was planned: screens, the data
model, the reminder flow, and the test plan, often with diagrams.

**They describe the app as it was planned, not as it is now.** They were written before the
cleanup that split the app into modules and fixed its reminder bugs. File paths, package names,
library versions and code listings refer to the old single-module layout. Where a document and
the code disagree, the code is right, and the [decision records](../adr/README.md) explain why
it changed.

| Phase | Document | Covers |
|---|---|---|
| 0 | [Foundation](phase-0-foundation.md) | Build setup, theme, Hilt, the activity and navigation skeleton |
| 1 | [Data layer](phase-1-data-layer.md) | Room database, DataStore preferences, repositories |
| 2 | [Onboarding and medication management](phase-2-onboarding-medication-mgmt.md) | First-run flow, the medication form and list |
| 3 | [Notification engine](phase-3-notification-engine.md) | Alarms, the escalating reminders, notification actions, quiet hours |
| 4 | [Home dashboard](phase-4-home-dashboard.md) | Today's doses, and the dose screen opened from a reminder |
| 5 | [History and adherence](phase-5-history-adherence.md) | Adherence rates, the 7-day chart, editing past doses |
| 6 | [Settings and preferences](phase-6-settings-preferences.md) | Reminder settings, export, clearing history |
| 7 | [Accessibility and polish](phase-7-accessibility-polish.md) | TalkBack, contrast, dark mode, edge cases |
| 8 | [Testing](phase-8-testing.md) | The test plan and a manual QA script |

## Where the code differs

| The documents say | The code does | Why |
|---|---|---|
| One `app` module with `data`, `service`, `ui` and `util` packages | 19 modules: `:app`, `:feature:*`, `:core:*` | [ADR 0001](../adr/0001-modularize-by-layer-and-feature.md) |
| Medications inserted with `REPLACE`; `fallbackToDestructiveMigration()` (phase 1) | `ABORT` and `IGNORE` inserts; hand-written, tested migrations | [ADR 0008](../adr/0008-never-destroy-user-data-on-migration.md) |
| `allowBackup` with the template backup rules (phase 0) | Explicit rules: cloud backup only when end-to-end encrypted | [ADR 0009](../adr/0009-keep-all-data-on-the-device.md) |
| Both `USE_EXACT_ALARM` and `SCHEDULE_EXACT_ALARM`; a WorkManager dependency (phases 0 and 3) | Only `SCHEDULE_EXACT_ALARM`, with an inexact fallback and a banner; no WorkManager | [ADR 0003](../adr/0003-schedule-reminders-with-exact-alarms.md) |
| Reminder logic inside the broadcast receivers (phase 3) | Logic in `ReminderAlarmHandler` and `DoseActions`; receivers only delegate | [ADR 0004](../adr/0004-keep-reminder-logic-in-plain-kotlin.md) |
| `LocalDate.now()` called where needed (phases 2–7) | An injected `TimeProvider` | [ADR 0005](../adr/0005-inject-the-clock-and-coroutine-scopes.md) |
| String routes; a `MedicationActionScreen` (from phase 0) | Type-safe `@Serializable` routes; the dose screen lives in `:feature:dose` | [ADR 0011](../adr/0011-type-safe-navigation-and-private-deep-links.md) |
| In-app sound, vibration and tone settings (phases 1, 3 and 6) | One row that opens Android's channel settings | [ADR 0010](../adr/0010-let-the-notification-channel-own-sound.md) |
| A time zone setting (phases 1 and 6) | Removed. The scheduler never read it; the device's zone is always used | — |
| Export with `org.json` (phase 6) | kotlinx.serialization, which also works in plain JVM tests | — |
| Mocks throughout the test plan (phase 8) | Fakes from `:core:testing`, plus Robolectric, screenshot and device tests | [ADR 0006](../adr/0006-repository-interfaces-and-fakes-over-mocks.md), [ADR 0007](../adr/0007-run-most-tests-on-the-jvm.md) |
| Library versions from late 2024 (AGP 8.9, Kotlin 2.0) | Current versions in [libs.versions.toml](../../gradle/libs.versions.toml) | — |
