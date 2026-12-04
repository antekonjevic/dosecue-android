# 5. Inject the clock and coroutine scopes

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

Almost everything in DoseCue depends on the current time: which doses are due, what "today"
means on the dashboard, when a reminder escalates, the adherence windows in history. The code
called `LocalDate.now()` directly, so tests couldn't control time.

The dashboard and history screens noticed midnight with a `while (true)` loop. Because that loop
never finished, `./gradlew test` hung forever under `runTest`.

Broadcast receivers started work in ad-hoc `CoroutineScope(Dispatchers.IO)` instances, which
nothing tracked and tests couldn't replace.

## Decision

- **[`TimeProvider`](../../core/common/src/main/kotlin/com/ip/dosecue/core/common/time/TimeProvider.kt)
  is the only source of the current time.** It has `now()` and `zone()`; the zone is read on
  every call, so a timezone change takes effect immediately. Production code uses
  `SystemTimeProvider`, and tests use `FakeTimeProvider`. App code never calls
  `LocalDate.now()`, `Instant.now()` or `System.currentTimeMillis()` directly.
- **"Today" is a cold flow.** `TimeProvider.currentDate()` emits the date and again at each
  local midnight, but only while something collects it (a ViewModel's
  `stateIn(WhileSubscribed)`). No loop runs when no screen is visible.
- **Work that must outlive a screen runs in the injected `@ApplicationScope` scope.** Receivers
  call `goAsync()` and finish their work in that scope.
- **Dispatchers are injected by role** (`@Dispatcher(IO)`), never referenced as `Dispatchers.IO`.

## Consequences

- Tests set the exact date and time, including midnight rollover and time zones, and
  time-dependent behaviour is deterministic.
- The JVM test suite finishes in seconds instead of hanging.
- Many constructors take one more parameter.
- While `currentDate()` is being collected there's always a pending delay (the next midnight),
  so tests must use `runCurrent()` instead of `advanceUntilIdle()`, which would never return.
  This is documented on the function.
- No lint rule enforces the ban on direct `now()` calls; reviewers have to catch them.
