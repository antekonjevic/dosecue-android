# 1. Split the app into layer and feature modules

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

DoseCue started as a single `app` module organised into packages (`data`, `service`, `ui`,
`util`). It is about 9,000 lines of Kotlin including tests. At that size one module with clean
packages is a legitimate choice, and the simpler one.

But package boundaries are only a convention: nothing stopped a screen from importing a DAO,
and in places that had happened. This repository exists to show how a production Android app
is structured, and the structure that teams adopt as an app grows is modules whose boundaries
the build enforces.

## Decision

Split the code into Gradle modules, following the layout of Google's
[Now in Android](https://github.com/android/nowinandroid) sample:

- **`:app`** is the shell: `Application`, `MainActivity`, and the navigation host that connects
  the features. It holds almost no logic.
- **`:feature:*`** has one module per user-facing feature (dashboard, dose, history,
  medications, onboarding, settings), each with its screens, ViewModels and navigation.
- **`:core:*`** is organised by layer: `model` and `common` (plain Kotlin), `database`,
  `datastore`, `data`, `domain`, `notifications`, `designsystem`, `ui`, plus the test-only
  `testing` and `screenshot-testing`.

The rules:

1. **Features never depend on each other.** `:app` connects them through navigation callbacks
   (see [0011](0011-type-safe-navigation-and-private-deep-links.md)).
2. **UI and domain code never see Room.** `:core:data` maps database entities to the plain
   `:core:model` types.
3. **`:core:model` and `:core:common` have no Android dependency**, so they compile and test
   fastest and can't reach for framework APIs.
4. **Ports for the platform live in the domain.** `:core:domain` defines `AlarmScheduler` and
   `ReminderNotifier`, and `:core:notifications` implements them (see
   [0004](0004-keep-reminder-logic-in-plain-kotlin.md)).
5. **`implementation` by default.** `api` is used only when a module's public signatures expose
   another module's types.

Each module's build file opens with a one-line comment saying what the module is for.

## Consequences

- The compiler enforces the boundaries: a feature that imports another feature or a DAO doesn't
  build.
- Gradle builds independent modules in parallel and reuses cached outputs. A change to one
  feature recompiles that feature and `:app`, not the whole app.
- There are 19 build files and more configuration work for Gradle. Convention plugins keep each
  file to a few lines (see [0002](0002-share-build-logic-with-convention-plugins.md)).
- `:app` must depend on `:core:database` and `:core:datastore` even though it never calls them,
  because Hilt has to see every module that contributes bindings.
- For a small app written by one person, this is more structure than strictly needed. If you're
  starting something this size, one module with the same package boundaries is a reasonable
  choice. Split it when build times or team ownership start to hurt.
