package com.ip.dosecue.core.common

/**
 * Deep links shared between the code that creates them (notifications) and the navigation
 * graph that resolves them, so the two can't drift apart.
 *
 * The `dosecue` scheme is deliberately not declared in any intent filter: these links only work
 * from the app's own explicit PendingIntents, not from other apps or the browser.
 */
object DeepLinks {
    /** Base of the dose screen link; the route appends `/{medicationId}/{scheduledTimeEpoch}`. */
    const val DOSE_BASE = "dosecue://dose"

    fun dose(medicationId: Long, scheduledEpochMillis: Long): String = "$DOSE_BASE/$medicationId/$scheduledEpochMillis"
}
