package com.ip.dosecue.core.common.time

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

/**
 * Single source of "now" for the whole app.
 *
 * Calling `LocalDate.now()` / `System.currentTimeMillis()` directly makes time-dependent logic
 * (reminders, "today" on the dashboard, adherence windows) impossible to test deterministically.
 * Everything that needs the current time injects this instead; tests use a fake.
 */
interface TimeProvider {
    fun now(): Instant

    /** The zone is read on every call, so a device timezone change is picked up immediately. */
    fun zone(): ZoneId
}

class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun now(): Instant = Instant.now()
    override fun zone(): ZoneId = ZoneId.systemDefault()
}

fun TimeProvider.nowZoned(): ZonedDateTime = now().atZone(zone())

fun TimeProvider.nowLocal(): LocalDateTime = nowZoned().toLocalDateTime()

fun TimeProvider.today(): LocalDate = nowZoned().toLocalDate()

fun TimeProvider.toInstant(dateTime: LocalDateTime): Instant = dateTime.atZone(zone()).toInstant()

/**
 * Emits today's date now and again each time the date rolls over at local midnight.
 *
 * This is a *cold* flow: it only ticks while someone collects it (e.g. a ViewModel `stateIn`
 * with `WhileSubscribed`), instead of an always-running `while (true)` loop that leaks work and
 * never lets `runTest` finish.
 *
 * Testing note: while this is being collected there is always a pending delay (the next
 * midnight), so use `runCurrent()` rather than `advanceUntilIdle()`, which would spin forever.
 */
fun TimeProvider.currentDate(): Flow<LocalDate> = flow {
    while (true) {
        val today = today()
        emit(today)
        val nextMidnight = today.plusDays(1).atStartOfDay(zone()).toInstant()
        delay(Duration.between(now(), nextMidnight).toMillis().coerceAtLeast(1L))
    }
}.distinctUntilChanged()
