package com.ip.dosecue.core.common.time

import app.cash.turbine.test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeProviderTest {

    @Test
    fun `currentDate emits today and again right after midnight`() = runTest {
        val time = VirtualClock(start = LocalDateTime.of(2026, 3, 10, 23, 0), scheduler = testScheduler)

        time.currentDate().test {
            assertEquals(LocalDate.of(2026, 3, 10), awaitItem())

            // Nothing before midnight...
            testScheduler.advanceTimeBy(59.minutes)
            expectNoEvents()

            // ...and the new date once it passes.
            testScheduler.advanceTimeBy(2.minutes)
            assertEquals(LocalDate.of(2026, 3, 11), awaitItem())

            // One emission per day, not per tick.
            testScheduler.advanceTimeBy(23.hours)
            expectNoEvents()
            cancelAndIgnoreRemainingEvents()
        }
    }
}

/** Advances with the coroutine test's virtual time. (`:core:testing` is Android-only, so not used here.) */
@OptIn(ExperimentalCoroutinesApi::class)
private class VirtualClock(start: LocalDateTime, private val scheduler: TestCoroutineScheduler) : TimeProvider {
    private val base: Instant = start.toInstant(ZoneOffset.UTC)
    override fun now(): Instant = base.plusMillis(scheduler.currentTime)
    override fun zone(): ZoneId = ZoneOffset.UTC
}
