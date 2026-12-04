package com.ip.dosecue.core.testing

import com.ip.dosecue.core.common.time.TimeProvider
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler

/**
 * A controllable clock.
 *
 * Set the time explicitly with [setNow], or pass a [scheduler] so the clock advances together with
 * the coroutine test's virtual time (`advanceTimeBy`, `delay`), which is how time-driven flows such
 * as `currentDate()` are tested without waiting for real midnight.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FakeTimeProvider(
    start: LocalDateTime = LocalDateTime.of(2026, 3, 10, 12, 0),
    private val zone: ZoneId = ZoneOffset.UTC,
    private val scheduler: TestCoroutineScheduler? = null,
) : TimeProvider {

    private var base: Instant = start.atZone(zone).toInstant()

    override fun now(): Instant = base.plusMillis(scheduler?.currentTime ?: 0L)

    override fun zone(): ZoneId = zone

    fun setNow(dateTime: LocalDateTime) {
        base = dateTime.atZone(zone).toInstant().minusMillis(scheduler?.currentTime ?: 0L)
    }
}
