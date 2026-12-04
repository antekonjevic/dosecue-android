# 6. Repository interfaces, tested with fakes rather than mocks

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

The ViewModel tests originally used mocks. A mock-based test describes *how* the code under
test talks to its dependencies ("`updateStatus` was called with `TAKEN`") rather than *what*
happened. Those tests break on harmless refactors, and every test has to restate how the
repository behaves by stubbing it, so the stubs drift from reality without anyone noticing.

## Decision

- **Each repository is an interface** in `:core:data` (`MedicationRepository`,
  `DoseLogRepository`, `UserPreferencesRepository`), implemented with Room or DataStore.
- **[`:core:testing`](../../core/testing/src/main/kotlin/com/ip/dosecue/core/testing) provides
  in-memory fakes** with the same observable behaviour, including flows that emit on every
  change. It also has `FakeTimeProvider`, `FakeAlarmScheduler` (records what was scheduled),
  `FakeReminderNotifier`, `MainDispatcherRule` and shared test data. Every module's tests use
  these through `testImplementation(projects.core.testing)`.
- **Tests assert on state:** what the fake contains afterwards, which alarms were recorded, what
  the UI state says. They don't check which methods were called.
- MockK stays available for values that can't be built on the JVM. Today it is used once, to
  create an `android.net.Uri` in `SettingsViewModelTest`.

## Consequences

- Tests read as statements about behaviour and survive refactoring.
- There's one fake per interface, shared by every module, instead of stubs scattered across
  tests.
- Fakes are code that has to match the real implementation. The Room side is checked separately
  by DAO and migration tests on a device, but nothing automatically checks that a fake still
  behaves like its real counterpart. A shared contract test run against both would close that
  gap; it hasn't been written.
