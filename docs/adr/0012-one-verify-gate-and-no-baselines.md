# 12. One `verify` gate, no baselines

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

Quality tools only help if they run on every change and their findings get fixed. When CI runs
checks that a developer can't easily run locally, the workflow becomes "push and see what
fails".

Baseline files (for detekt or Android Lint) record existing findings so they stop failing the
build. In practice they stay forever, and new code copies the patterns the baseline is hiding.

## Decision

- **One command runs every check:** `./gradlew verify` (defined in the root
  [build.gradle.kts](../../build.gradle.kts)). It runs:
  - Spotless with ktlint (formatting);
  - detekt with the Compose rules (static analysis);
  - Android Lint across all modules, with warnings treated as errors;
  - every module's unit, Robolectric and screenshot tests;
  - the Kover coverage floor.
- **CI runs the same command** ([ci.yml](../../.github/workflows/ci.yml)) with
  `-PwarningsAsErrors=true`, so Kotlin compiler warnings also fail. It then builds the
  R8-shrunk release APK and, in a second job, runs the device tests on a managed emulator.
- **No baselines.** A finding is fixed, or suppressed at that spot with a comment saying why
  (`@Suppress("SpreadOperator") // runs once at startup...`). Each override in
  [detekt.yml](../../config/detekt/detekt.yml) states its reason.
- **ktlint reads [`.editorconfig`](../../.editorconfig)** with the `android_studio` style, so
  Android Studio's formatter and CI agree.
- **CI follows least privilege:** third-party actions are pinned to commit SHAs, workflow
  permissions are minimal, and Dependabot proposes updates for Gradle dependencies and actions.

## Consequences

- "Passes `verify` locally" means "passes CI", apart from the device tests.
- There's no backlog of ignored findings.
- Adopting a stricter rule means fixing the whole codebase in the same change.
- Compiler warnings fail only in CI, so a warning can reach a pull request before it's caught.
  That's deliberate: a warning shouldn't block a local build while someone is mid-edit.
