# Contributing to DoseCue

Thanks for your interest. DoseCue is a reference project, so a contribution is welcome when it
makes the app work better *or* makes it a clearer example to learn from: bug fixes, tests,
documentation, dependency updates, and simplifications. For a new feature or a structural
change, please open an issue first so we can agree on the approach before you write the code.

## Getting set up

Follow [Building](README.md#building) in the README. Before working on the code, read the
[architecture overview](README.md#architecture) and skim the
[decision records](docs/adr/README.md), which explain choices that may otherwise look odd.

## The one command to run

```sh
./gradlew verify
```

This runs formatting, detekt, Android Lint, every module's unit and screenshot tests, and the
coverage check. CI runs the same command with `-PwarningsAsErrors=true`, then builds a release
APK and runs the device tests. If `verify` passes locally, CI will almost always pass too
([ADR 0012](docs/adr/0012-one-verify-gate-and-no-baselines.md)).

`./gradlew spotlessApply` fixes formatting. There are no baselines: fix a detekt or lint finding,
or suppress it at that spot with a comment saying why:

```kotlin
@Suppress("SpreadOperator") // runs once at startup; the array copy is irrelevant
```

## Where code goes

| You're adding... | Put it in |
|---|---|
| A screen or user-facing flow | The `:feature:*` module it belongs to, or a new one (see below) |
| A rule about doses, schedules or reminders | `:core:domain` |
| A field or table | `:core:database` (entity, DAO, migration), `:core:model`, and the mapping in `:core:data` |
| A user setting | `:core:datastore`, `UserPreferences` in `:core:model`, and `UserPreferencesRepository` |
| Anything that touches AlarmManager or notifications | `:core:notifications`, behind an interface defined in `:core:domain` |
| A colour, text style or generic component | `:core:designsystem` |
| A composable that several features use to show app data | `:core:ui` |
| A fake or test helper that more than one module needs | `:core:testing` |
| Build configuration shared by modules | A convention plugin in `build-logic/` |

Features must not depend on each other. If two features need the same thing, it belongs in a
`:core` module.

### Adding a feature module

1. Create `feature/<name>/build.gradle.kts`:

   ```kotlin
   // One line saying what this feature is for.
   plugins {
       alias(libs.plugins.dosecue.android.feature)
   }

   android {
       namespace = "com.ip.dosecue.feature.<name>"
   }
   ```

   The convention plugin adds Compose, Hilt, navigation, the standard `:core` dependencies and
   the test setup.
2. Add `include(":feature:<name>")` to [settings.gradle.kts](settings.gradle.kts).
3. Under `src/main/kotlin/com/ip/dosecue/feature/<name>/`, add a `navigation/` file with a
   `@Serializable` route, a `NavGraphBuilder.<name>Screen(...)` extension and a
   `NavController.navigateTo<Name>()` helper. Copy
   [DoseNavigation.kt](feature/dose/src/main/kotlin/com/ip/dosecue/feature/dose/navigation/DoseNavigation.kt)
   as a starting point.
4. Add `implementation(projects.feature.<name>)` to [app/build.gradle.kts](app/build.gradle.kts)
   and register the screen in
   [DoseCueNavHost.kt](app/src/main/kotlin/com/ip/dosecue/navigation/DoseCueNavHost.kt).
5. Add a ViewModel test and a screenshot test (see [Tests](#tests)).

## Conventions

### Kotlin

- Formatting comes from [.editorconfig](.editorconfig): ktlint's `android_studio` style with
  140-character lines. Android Studio's formatter produces the same result.
- **Never read the clock directly.** Inject `TimeProvider` instead of calling `LocalDate.now()`,
  `Instant.now()` or `System.currentTimeMillis()`
  ([ADR 0005](docs/adr/0005-inject-the-clock-and-coroutine-scopes.md)).
- **Never create your own coroutine scopes or name dispatchers.** Use `viewModelScope`, the
  injected `@ApplicationScope` scope for work that must outlive a screen, and
  `@Dispatcher(IO)` instead of `Dispatchers.IO`.
- Comments explain *why*, not what the next line does.

### UI

- **Every screen follows one pattern.** A public `XScreen` gets the ViewModel and handles
  navigation. An `internal`, stateless `XContent` takes an `XUiState` and callbacks, and has
  `@Preview`s for its main states. See
  [DashboardScreen.kt](feature/dashboard/src/main/kotlin/com/ip/dosecue/feature/dashboard/DashboardScreen.kt).
- **The ViewModel exposes one `StateFlow<XUiState>`.** When the state is derived from repository
  flows, build it with `stateIn(SharingStarted.WhileSubscribed(5_000))`, so the work stops when
  the screen isn't visible (as in `DashboardViewModel`). Screens that edit local state, such as
  the medication form, keep a private `MutableStateFlow` instead.
- **Read navigation arguments with `savedStateHandle.toRoute<XRoute>()`**, never by string key.
  In tests, build the handle from the route with `SavedStateHandle(route = XRoute(...))` from
  `navigation-testing`. That needs Robolectric (`@RunWith(AndroidJUnit4::class)`), because the
  arguments are stored in a real `Bundle`.
- **All text goes in string resources,** with `plurals` wherever a number appears ("1 dose",
  "2 doses").
- **Format times and dates** with `rememberTimeFormatter()` and `rememberDateFormatter()` from
  `:core:designsystem`, so they follow the device's locale and 12/24-hour setting. Never
  hard-code a pattern like `"h:mm a"`.
- **Accessibility is part of done.** Icons that carry meaning get a content description, section
  titles are marked as headings, and swipe-only actions also have an accessibility action. A new
  colour pairing must be added to
  [ThemeContrastTest](core/designsystem/src/test/kotlin/com/ip/dosecue/core/designsystem/theme/ThemeContrastTest.kt).

## Tests

Write the test at the lowest layer that can catch the problem
([ADR 0007](docs/adr/0007-run-most-tests-on-the-jvm.md)):

| What you're testing | Kind of test | Location |
|---|---|---|
| Domain rules, ViewModels, repositories | JVM unit test with fakes | `src/test` |
| What Android receives (alarms, notifications, intents) | Robolectric | `src/test` in `:core:notifications` |
| Screen behaviour and appearance | Compose UI test plus `captureMultiTheme` screenshots | `src/test` in the feature |
| DAOs, migrations, the full app | Device test | `src/androidTest` |

- **A bug fix starts with a test that fails without the fix.**
- **Use the fakes in `:core:testing`**, not mocks. If a fake can't do what your test needs,
  extend the fake ([ADR 0006](docs/adr/0006-repository-interfaces-and-fakes-over-mocks.md)).
- **After an intended UI change**, run `./gradlew recordRoborazziDebug`, then look at the changed
  PNGs in `git diff` before committing them. If CI fails on screenshots, the `verify-reports`
  artifact contains the expected, actual and comparison images.
- **Two traps with coroutine tests:**
  - While a ViewModel collects `TimeProvider.currentDate()`, use `runCurrent()`, not
    `advanceUntilIdle()`. There is always a pending delay until midnight, so
    `advanceUntilIdle()` never returns.
  - Create ViewModels inside the test, or in a function the test calls, not as a property
    initializer. JUnit initializes properties before `MainDispatcherRule` installs the test
    dispatcher.

## Changing the database

1. Change the entity and increase `version` in
   [AppDatabase.kt](core/database/src/main/kotlin/com/ip/dosecue/core/database/AppDatabase.kt).
2. Build. Room writes the new schema to `core/database/schemas/`; commit it.
3. Add a migration to
   [Migrations.kt](core/database/src/main/kotlin/com/ip/dosecue/core/database/Migrations.kt) and
   to `Migrations.ALL`. Never add `fallbackToDestructiveMigration()`
   ([ADR 0008](docs/adr/0008-never-destroy-user-data-on-migration.md)).
4. Extend `MigrationTest` and run it:
   `./gradlew :core:database:pixel6Api36DebugAndroidTest`.
5. Update the mapping in `:core:data` and the fakes in `:core:testing`.

## Dependencies

- Every version goes in [gradle/libs.versions.toml](gradle/libs.versions.toml). Build files
  refer to `libs.<alias>` and never contain a version number.
- Dependabot opens grouped update PRs every week, and CI decides whether they're safe.
- Check the merged release manifest after adding a library. A library that adds the `INTERNET`
  permission changes a core promise of the app
  ([ADR 0009](docs/adr/0009-keep-all-data-on-the-device.md)).

## Decisions

If your change makes a significant choice, one a future reader might question, add a decision
record in [docs/adr/](docs/adr/README.md) in the same pull request.

## Pull requests

- Keep each pull request to one concern. A refactor and a behaviour change are easier to review
  separately.
- Write commit messages in the imperative mood, with a short subject line ("Fix snooze not
  cancelling the follow-up reminder") and a body that explains why.
- Fill in the [pull request template](.github/pull_request_template.md). Its checklist covers
  the steps that are easy to forget.

## Releasing

Maintainers only. Versions follow [Semantic Versioning](https://semver.org/)
([ADR 0013](docs/adr/0013-derive-version-code-from-version-name.md)).

1. Set `appVersion` in [app/build.gradle.kts](app/build.gradle.kts). The `versionCode` is
   derived from it.
2. In [CHANGELOG.md](CHANGELOG.md), rename `[Unreleased]` to `[X.Y.Z] - YYYY-MM-DD` and add a new,
   empty `[Unreleased]` section above it.
3. Merge to `main`, then tag the merge commit: `git tag vX.Y.Z && git push origin vX.Y.Z`.
4. The [release workflow](.github/workflows/release.yml) checks the tag against `appVersion`,
   runs `verify`, builds a signed App Bundle and APK, and drafts a GitHub release. Review the
   draft and publish it. Uploading to Google Play is a manual step.

The workflow needs these repository secrets: `DOSECUE_KEYSTORE_BASE64` (the upload keystore,
base64-encoded), `DOSECUE_KEYSTORE_PASSWORD`, `DOSECUE_KEY_ALIAS` and `DOSECUE_KEY_PASSWORD`.

## Reporting problems

Open an issue with the **Bug report** form, which asks for the Android version, the device, and
the steps to reproduce. For a security problem, please don't open a public issue. Follow the
[security policy](SECURITY.md) instead.

By contributing, you agree that your contributions are licensed under the
[MIT License](LICENSE).
