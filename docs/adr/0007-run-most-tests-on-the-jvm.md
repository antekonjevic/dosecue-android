# 7. Run most tests on the JVM

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

Tests on a device or emulator are slow, need setup, and are the flakiest layer. Yet a lot of
what can go wrong in an Android app is Android-specific: what AlarmManager receives, what a
notification contains, how a screen behaves and looks in light and dark mode. Pushing all of
that to device tests means it runs rarely.

## Decision

Most tests run on the JVM; device tests cover only what needs a real device.

| Layer | Tools | Runs on | Covers |
|---|---|---|---|
| Unit | JUnit 4, kotlinx-coroutines-test, Turbine, fakes ([0006](0006-repository-interfaces-and-fakes-over-mocks.md)) | JVM | Reminder rules, dose actions, ViewModels, repositories, export |
| Android framework | Robolectric | JVM | Alarms, notifications and intents as Android sees them |
| UI and screenshots | Compose UI tests and [Roborazzi](https://github.com/takahirom/roborazzi), under Robolectric | JVM | Interactions, and every screen in light and dark mode compared against golden images |
| Device | AndroidX Test, Hilt testing, a Gradle-managed emulator | Emulator | Room DAOs and migrations on real SQLite, and one end-to-end journey from first launch to a dose marked as taken |

- **Golden images live next to the code** in each feature's `src/test/screenshots/`. A feature's
  `unitTests` task runs `verifyRoborazziDebug`, so any visual change fails the build until
  someone re-records the images and reviews the diff.
- **[`ThemeContrastTest`](../../core/designsystem/src/test/kotlin/com/ip/dosecue/core/designsystem/theme/ThemeContrastTest.kt)
  checks every text and background colour pair** against WCAG AA (4.5:1 for text, 3:1 for
  graphics), in both themes.
- **Kover aggregates coverage from the JVM tests**, and `verify` fails if line coverage drops
  below 70%. The floor may be raised, never lowered.
- **Device tests run on a Gradle-managed emulator** (`./gradlew pixel6Api36DebugAndroidTest`), so
  the command and the device are the same locally and in CI.

## Consequences

- `./gradlew verify` runs every test except the device tests in a few minutes, with no emulator.
- Visual regressions show up as image diffs in pull requests instead of in a manual check.
- Robolectric is a simulation. Real alarm delivery under Doze and manufacturer-specific battery
  restrictions still need a check on hardware.
- Rendering differs slightly between machines. A 0.1% pixel tolerance absorbs anti-aliasing
  differences between a Mac and Linux CI without hiding real changes.
- The coverage floor counts only JVM tests, so code tested only on a device (the DAOs) counts
  as uncovered.
