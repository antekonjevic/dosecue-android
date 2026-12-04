package com.ip.dosecue.core.domain.reminder

import java.time.Duration

/**
 * The escalation ladder for a single dose.
 *
 * ```
 * INITIAL (at the dose time) ──(10 min)──▶ FOLLOW_UP ──(25 min)──▶ FINAL: mark MISSED, silent notice
 *    ▲
 * RETRY (after snooze, or when quiet hours end) behaves like INITIAL
 * ```
 * Taking or skipping the dose at any point cancels the rest of the ladder.
 */
enum class ReminderStage {
    /**
     * First reminder, at the dose time itself: the time the user chose is when they're told to take
     * it. Also schedules the *next* occurrence.
     */
    INITIAL,

    /** Re-delivery of the first reminder after a snooze or quiet hours. Never schedules ahead. */
    RETRY,

    /** Second, still-audible nudge. */
    FOLLOW_UP,

    /** Gives up: records the dose as missed. */
    FINAL,
}

/**
 * Timing of the reminder ladder after the first reminder, in one place so the behaviour is easy to
 * read and tune. The first reminder needs no setting: it fires at the dose time.
 */
object ReminderTiming {
    /** Delay from a reminder (INITIAL or RETRY) to the FOLLOW_UP. */
    val FOLLOW_UP_DELAY: Duration = Duration.ofMinutes(10)

    /** Delay from the FOLLOW_UP to FINAL (35 minutes after the first reminder in total). */
    val FINAL_DELAY: Duration = Duration.ofMinutes(25)
}
