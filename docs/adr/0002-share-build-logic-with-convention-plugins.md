# 2. Share build configuration through convention plugins

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

With 19 modules (see [0001](0001-modularize-by-layer-and-feature.md)), copying the `android {}`
block into each build file means SDK levels, the Java target, Compose setup, lint options and
test dependencies drift apart over time. The common ways to share build configuration:

- **`subprojects {}` / `allprojects {}` in the root build file.** One project configures
  another, which is implicit, hard to follow, and incompatible with Gradle's project isolation.
- **Precompiled script plugins in `buildSrc`.** These work, but any change to `buildSrc`
  invalidates the whole build.
- **Convention plugins in an included build.** Each module applies the plugin for its kind
  explicitly, and Gradle builds the plugins like any other project.

## Decision

Shared configuration lives in convention plugins in [`build-logic/`](../../build-logic), an
included build (`pluginManagement { includeBuild("build-logic") }` in `settings.gradle.kts`).
There is one plugin per kind of module:

| Plugin | Applied by | What it sets up |
|---|---|---|
| `dosecue.android.application` | `:app` | SDK levels, Compose, Android Lint for all modules, the managed test device |
| `dosecue.android.library` | Android `:core:*` modules | SDK levels, Java 17, desugaring, unit-test dependencies, a `unitTests` task, Kover |
| `dosecue.android.library.compose` | `designsystem`, `ui`, `screenshot-testing` | The library setup plus Compose and Compose lint checks |
| `dosecue.android.feature` | `:feature:*` | Compose, Hilt, serialization, Robolectric, Roborazzi in verify mode, and the standard `:core:*` dependencies |
| `dosecue.android.room` | `:core:database` | KSP, Room, and schema export (also added as test assets for migration tests) |
| `dosecue.jvm.library` | `:core:model`, `:core:common` | Kotlin/JVM with Java 17 |
| `dosecue.hilt` | Any module that uses injection | KSP and Hilt, in an Android or a pure-JVM flavour |
| `dosecue.android.robolectric` | `:core:notifications` and features | Robolectric, with Android resources in unit tests |
| `dosecue.android.test` | `:baselineprofile` | A test module that drives the app's APK |

Versions live only in [`gradle/libs.versions.toml`](../../gradle/libs.versions.toml). The
convention plugins read the catalog, and the convention plugin ids are declared there without a
version. The build-logic project uses `compileOnly` for AGP and Kotlin, and the root build file
loads each plugin once (`apply false`), so every module shares one copy.

## Consequences

- A typical feature module's build file is a plugin line and a namespace.
- SDK levels and the Java target are set in one place (`AndroidSdk` in
  [`KotlinAndroid.kt`](../../build-logic/convention/src/main/kotlin/com/ip/dosecue/buildlogic/KotlinAndroid.kt)).
- No project configures another, so the build works with the configuration cache.
- Newcomers have to look in one more place to see what a module's build actually does. Each
  plugin class has a KDoc comment saying what it's for and why.
- Inside plugin classes, the catalog is accessed by string alias
  (`libs.library("room-runtime")`), so a typo fails when Gradle configures the build, not at
  compile time.
