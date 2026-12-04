# 14. Ship a baseline profile before measuring its effect

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

A [baseline profile](https://developer.android.com/topic/performance/baselineprofiles/overview)
lists the code an app runs at startup and on common paths, so Android can compile it ahead of
time when the app is installed. Google recommends one for every app.

We measured cold start on the Android 16 arm64 emulator used during development. With the
profile it was *slower*: a median of 391 ms against 318 ms over 15 runs. Google states that
emulator benchmarks don't represent real devices, and no physical device has been measured yet.

## Decision

- Keep the [`:baselineprofile`](../../baselineprofile) module. It has a generator that walks the
  daily-use journey, and a startup benchmark that compares launches with and without the
  profile.
- The profile is generated on demand and committed (`app/src/release/generated/baselineProfiles`),
  instead of being regenerated on every build. DEX layout optimization is on, and
  `profileinstaller` applies the profile to installs that don't come through Google Play.
- No speed-up is claimed anywhere until it has been measured on real hardware. The emulator
  result and the command to measure are recorded in
  [`StartupBenchmark`](../../baselineprofile/src/main/kotlin/com/ip/dosecue/baselineprofile/StartupBenchmark.kt).

## Consequences

- The app follows platform guidance at almost no cost to normal builds.
- The benefit is unverified and might be neutral. To settle it, connect a physical device and run
  `./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest -PbaselineProfileOnConnectedDevice`,
  then supersede this ADR with the numbers.
- The profile has to be regenerated after significant UI changes. An outdated profile does no
  harm; it just helps less.
