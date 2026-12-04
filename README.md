# DoseCue

[![CI](https://github.com/antekonjevic/dosecue-android/actions/workflows/ci.yml/badge.svg)](https://github.com/antekonjevic/dosecue-android/actions/workflows/ci.yml)

DoseCue is an Android app that reminds you to take your medication and keeps a record of every
dose. Everything stays on your phone: there are no accounts, and the app has no network access.

It is also a **reference project**. It is built, tested and packaged as if it were shipping to
Google Play, but it isn't published there. Its purpose is to show, in a small but complete app,
how a modern Android project can be structured, tested, checked and released. The
[decision records](docs/adr/README.md) explain the reasoning behind each choice.

<table>
  <tr>
    <td><img src="feature/dashboard/src/test/screenshots/dashboard_light.png" width="200" alt="Dashboard: today's progress, a dose due soon with a Mark as taken button, and completed and upcoming doses"></td>
    <td><img src="feature/dose/src/test/screenshots/dose_light.png" width="200" alt="Dose screen opened from a reminder, with Taken, Skip and Snooze buttons"></td>
    <td><img src="feature/history/src/test/screenshots/history_dark.png" width="200" alt="Adherence history in dark mode: weekly and monthly rates and a bar chart of the last 7 days"></td>
    <td><img src="feature/medications/src/test/screenshots/medication_form_light.png" width="200" alt="The form for adding a medication"></td>
  </tr>
</table>

<sub>These are the golden images from the screenshot tests, so they always match the current UI.</sub>

## Features

- **Reminders that escalate.** A notification at each dose time and a follow-up 10 minutes
  later. Without a response, the dose is recorded as missed after 35 minutes.
- **Act from the notification:** Taken, Skip or Snooze. Tapping it opens the dose screen.
- **Quiet hours.** Reminders that fall inside them are delivered when they end, not dropped.
- **Flexible schedules:** daily, twice daily, every other day, or on chosen days of the week, at
  one or more times a day, with an optional end date.
- **Today at a glance** on the dashboard, and an **adherence history** with weekly and monthly
  rates, where past doses can be corrected.
- **Export** of medications and dose history as JSON.
- Light and dark themes, a themed app icon, TalkBack support, and colour contrast that meets
  WCAG AA (checked by a test).

## What to look at

If you're here to learn, these are the parts worth reading:

| Topic | Where |
|---|---|
| Modules by layer and feature, with build rules in convention plugins | [settings.gradle.kts](settings.gradle.kts), [build-logic/](build-logic/convention/src/main/kotlin) |
| Business rules with no Android dependency, tested on the JVM | [core/domain](core/domain/src/main/kotlin/com/ip/dosecue/core/domain) |
| Reliable alarms: exact or inexact, reboots, time zone changes, alarm identity | [core/notifications/…/alarm](core/notifications/src/main/kotlin/com/ip/dosecue/core/notifications/alarm) |
| The screen pattern: stateful `Screen`, stateless `Content`, `@Preview`s, a `UiState` | [feature/dashboard](feature/dashboard/src/main/kotlin/com/ip/dosecue/feature/dashboard) |
| Type-safe navigation across independent feature modules | [DoseCueNavHost.kt](app/src/main/kotlin/com/ip/dosecue/navigation/DoseCueNavHost.kt) |
| An injectable clock, and "today" as a flow that ticks at midnight | [TimeProvider.kt](core/common/src/main/kotlin/com/ip/dosecue/core/common/time/TimeProvider.kt) |
| Room migrations tested against exported schemas | [core/database](core/database) |
| Fakes instead of mocks, shared by every module | [core/testing](core/testing/src/main/kotlin/com/ip/dosecue/core/testing) |
| Screenshot tests on the JVM, in light and dark mode | [core/screenshot-testing](core/screenshot-testing/src/main/kotlin/com/ip/dosecue/core/screenshottesting/ScreenshotHelpers.kt), `feature/*/src/test` |
| A test that keeps every colour pair readable | [ThemeContrastTest.kt](core/designsystem/src/test/kotlin/com/ip/dosecue/core/designsystem/theme/ThemeContrastTest.kt) |
| An end-to-end test with Hilt test modules | [app/src/androidTest](app/src/androidTest/kotlin/com/ip/dosecue) |
| CI: one gate, SHA-pinned actions, code scanning, a managed emulator | [ci.yml](.github/workflows/ci.yml) |
| A signed release built from a version tag | [release.yml](.github/workflows/release.yml) |
| A baseline profile and a startup benchmark | [baselineprofile/](baselineprofile/src/main/kotlin/com/ip/dosecue/baselineprofile) |
| Backup rules suitable for health data | [data_extraction_rules.xml](app/src/main/res/xml/data_extraction_rules.xml) |

## Architecture

The app follows Google's [recommended app architecture](https://developer.android.com/topic/architecture):
UI, domain and data layers, with unidirectional data flow. Each ViewModel exposes one
`StateFlow` of UI state built from repository flows. Screens render that state and report user
actions back to the ViewModel as calls.

The code is split into Gradle modules ([ADR 0001](docs/adr/0001-modularize-by-layer-and-feature.md)).
Arrows show dependencies:

```mermaid
flowchart TD
    app[":app<br/>Application, MainActivity, navigation host"]
    features[":feature:*<br/>dashboard · dose · history<br/>medications · onboarding · settings"]
    notifications[":core:notifications<br/>AlarmManager, notifications, receivers"]
    ui[":core:ui<br/>model-aware UI pieces"]
    designsystem[":core:designsystem<br/>theme, components"]
    domain[":core:domain<br/>reminder rules, dose actions"]
    data[":core:data<br/>repositories, export"]
    database[":core:database<br/>Room"]
    datastore[":core:datastore<br/>preferences"]

    subgraph plain ["Plain Kotlin, no Android"]
        model[":core:model"]
        common[":core:common<br/>clock, coroutines, deep links"]
    end

    app --> features
    app --> notifications
    features --> ui
    features --> domain
    ui --> designsystem
    notifications -- "implements AlarmScheduler and ReminderNotifier" --> domain
    domain --> data
    data --> database
    data --> datastore
    data --> plain
```

Only the main edges are drawn: almost every module uses `:core:model` and `:core:common`. The
rules the build enforces:

- **Features never depend on each other.** `:app` wires them together through navigation
  callbacks ([ADR 0011](docs/adr/0011-type-safe-navigation-and-private-deep-links.md)).
- **UI and domain code never see Room.** Repositories map database entities to `:core:model`
  types.
- **The domain defines what it needs from the platform** (`AlarmScheduler`, `ReminderNotifier`),
  and `:core:notifications` implements it. The reminder logic can therefore be tested without a
  device ([ADR 0004](docs/adr/0004-keep-reminder-logic-in-plain-kotlin.md)).
- **Test-only modules stay out of the app:** `:core:testing` (fakes) and
  `:core:screenshot-testing` (Roborazzi helpers) are used only as `testImplementation`.

### How a reminder works

Reminders use exact alarms when the user allows them, and fall back to inexact alarms with an
explanation when they don't ([ADR 0003](docs/adr/0003-schedule-reminders-with-exact-alarms.md)).
This is what happens when an alarm fires:

```mermaid
sequenceDiagram
    participant AM as AlarmManager
    participant Rx as DoseAlarmReceiver<br/>(:core:notifications)
    participant H as ReminderAlarmHandler<br/>(:core:domain)
    participant Logs as DoseLogRepository<br/>(:core:data)
    participant S as AlarmScheduler
    participant N as ReminderNotifier

    AM->>Rx: alarm for (medication, dose time, stage)
    Rx->>H: onAlarm(dose, stage) on the application scope
    opt stage is INITIAL
        H->>S: schedule the next occurrence of this time slot first
    end
    H->>Logs: get or create the dose's log entry
    alt dose already taken or skipped
        Note over H: nothing more to do
    else stage is FINAL
        H->>Logs: mark the dose MISSED
        H->>N: silent "missed" notice
    else inside quiet hours
        H->>S: RETRY when quiet hours end
    else otherwise
        H->>N: reminder with Taken / Skip / Snooze
        H->>S: next stage: FOLLOW_UP after 10 min, then FINAL after 25 min
    end
```

Tapping **Taken** on the notification calls `DoseActions.markTaken`, the same method the
dashboard and the dose screen use. It records the dose, cancels the remaining stages and removes
the notification. After a reboot, an app update, or a time, time zone or permission change,
`RescheduleAlarmsReceiver` rebuilds every alarm from the database.

## Tech stack

| Area | Libraries and tools |
|---|---|
| UI | Jetpack Compose, Material 3, Navigation Compose with type-safe routes |
| Architecture | ViewModel, Kotlin coroutines and Flow, Hilt |
| Data | Room, DataStore (Preferences), kotlinx.serialization |
| Platform | AlarmManager, notifications, broadcast receivers |
| Testing | JUnit 4, Turbine, kotlinx-coroutines-test, Robolectric, Roborazzi, Compose UI tests, Hilt testing, Gradle managed devices, Kover |
| Code quality | Spotless with ktlint, detekt with Compose rules, Android Lint with Compose lint checks |
| Build | Gradle Kotlin DSL, version catalog, convention plugins, configuration cache |
| Release | R8, Baseline Profiles, Macrobenchmark, GitHub Actions, Dependabot |
| Debug builds only | LeakCanary, StrictMode |

The app supports Android 7.0 (API 24) and later and targets Android 16 (API 36). All versions
are in [gradle/libs.versions.toml](gradle/libs.versions.toml), and Dependabot proposes updates
weekly.

## Building

### Requirements

- **Android Studio**, a current stable release. The project uses Android Gradle Plugin 9.5,
  and older versions of Android Studio can't sync it (they report an "incompatible version of
  the Android Gradle plugin").
- **JDK 17 or newer** for command-line builds. CI uses JDK 21, and Android Studio's bundled JDK
  works too.
- **Android SDK platform 37.2** (the `compileSdk`). Android Studio offers to install missing SDK
  packages when it first syncs the project.
- **The SDK's location.** Android Studio writes it to `local.properties` (git-ignored) on the
  first sync. To build from the command line without opening the project in Android Studio
  first, set the `ANDROID_HOME` environment variable to your SDK directory instead.

### Build and run

```sh
git clone https://github.com/antekonjevic/dosecue-android.git
cd dosecue-android
./gradlew :app:installDebug
```

Or open the folder in Android Studio and run the `app` configuration. The debug build is named
*DoseCue Debug* and has the application ID `com.ip.dosecue.debug`, so it can be installed next
to a release build.

### Everyday commands

| Command | What it does |
|---|---|
| `./gradlew verify` | Everything CI checks: formatting, detekt, Android Lint, all JVM tests including screenshot comparisons, and the coverage floor. Run it before you push. |
| `./gradlew verify -PwarningsAsErrors=true` | The same, with Kotlin compiler warnings as errors, exactly as CI runs it |
| `./gradlew spotlessApply` | Fixes formatting |
| `./gradlew :feature:dashboard:unitTests` | Runs one module's JVM tests |
| `./gradlew recordRoborazziDebug` | Re-records the golden images after an intended UI change. Review the image diff before committing. |
| `./gradlew koverHtmlReport` | Writes a coverage report to `build/reports/kover/html/` |
| `./gradlew pixel6Api36DebugAndroidTest` | Runs the device tests on an emulator that Gradle downloads, starts and stops |
| `./gradlew connectedDebugAndroidTest` | Runs the device tests on a connected phone or a running emulator |

Lint, detekt and test reports are written to each module's `build/reports/` directory.

### Release builds

`./gradlew :app:assembleRelease` builds an APK shrunk with R8, and `./gradlew :app:bundleRelease`
builds an App Bundle. Both are unsigned unless signing is configured, which is fine for
everything except publishing.

To sign, create `keystore.properties` in the repository root. Git ignores it, and the `storeFile`
path is relative to `app/`:

```properties
storeFile=../upload.keystore
storePassword=…
keyAlias=…
keyPassword=…
```

CI signs with the environment variables `DOSECUE_KEYSTORE_FILE`, `DOSECUE_KEYSTORE_PASSWORD`,
`DOSECUE_KEY_ALIAS` and `DOSECUE_KEY_PASSWORD` instead. Pushing a version tag builds a signed
release; [CONTRIBUTING.md](CONTRIBUTING.md#releasing) describes the steps.

### Baseline profile

The [baseline profile](https://developer.android.com/topic/performance/baselineprofiles/overview)
is committed in `app/src/release/generated/baselineProfiles`. Regenerate it after significant
UI changes:

```sh
# On an emulator that Gradle manages (needs about 8 GB of free disk space)
./gradlew :app:generateBaselineProfile

# Or on a connected device or running emulator (Android 13+ or rooted)
./gradlew :app:generateBaselineProfile -PbaselineProfileOnConnectedDevice
```

Its effect on startup has not been measured on a physical device yet
([ADR 0014](docs/adr/0014-ship-a-baseline-profile-before-measuring-it.md)). To measure it:
`./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest -PbaselineProfileOnConnectedDevice`.

### App icon

The icon's source is [docs/brand/app-icon.svg](docs/brand/app-icon.svg).
[scripts/generate-icons.sh](scripts/generate-icons.sh) renders the raster icons for Android 7.x
and the Play Store icon from it (it runs on macOS only). The adaptive vector icon for Android 8+
is kept in sync by hand.

## Project layout

```text
app/                    Application shell: MainActivity, navigation host, app-wide wiring
feature/                One module per feature: dashboard, dose, history, medications,
                        onboarding, settings
core/
  model/                Plain Kotlin data types
  common/               Clock, coroutine scopes and dispatchers, deep links (plain Kotlin)
  database/             Room entities, DAOs, migrations, exported schemas
  datastore/            User preferences
  data/                 Repositories and data export
  domain/               Reminder rules, dose actions, schedule calculation
  notifications/        Alarms, notifications, broadcast receivers
  designsystem/         Theme and app-agnostic components
  ui/                   UI pieces that know the app's model (status labels, progress, banners)
  testing/              Fakes and test helpers for every module's tests
  screenshot-testing/   Roborazzi helpers
baselineprofile/        Baseline profile generator and startup benchmark
build-logic/            Convention plugins shared by all modules
config/detekt/          detekt configuration
docs/                   Decision records, privacy and release notes, design history
scripts/                Icon generation
gradle/libs.versions.toml   Every dependency and plugin version
```

## Documentation

- [Architecture decision records](docs/adr/README.md): why the project is built the way it is
- [CONTRIBUTING.md](CONTRIBUTING.md): how to make a change, the conventions, and how to release
- [SECURITY.md](SECURITY.md): how to report a security problem privately
- [CHANGELOG.md](CHANGELOG.md): what changed in each version
- [Privacy policy](docs/privacy-policy.md) and [Google Play data-safety answers](docs/release/play-data-safety.md)
- [Original design documents](docs/sdd/README.md): the specs the app was first built from (historical)

## Disclaimer

DoseCue is a reminder aid, not a medical device. Don't rely on it as the only safeguard for
medication that is critical to your health.

## License

DoseCue is released under the [MIT License](LICENSE).
