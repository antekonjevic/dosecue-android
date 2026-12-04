package com.ip.dosecue.core.notifications

import android.content.BroadcastReceiver
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Runs suspending work from [BroadcastReceiver.onReceive], which must return quickly.
 *
 * `goAsync()` keeps the receiver (and the process) alive until `finish()` is called; the work runs
 * in the injected application scope rather than an ad-hoc `CoroutineScope(Dispatchers.IO)`.
 * Failures are logged rather than crashing the process from a background broadcast.
 */
fun BroadcastReceiver.launchAsync(scope: CoroutineScope, tag: String, block: suspend () -> Unit) {
    val pendingResult = goAsync()
    scope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (
            // Deliberately broad: a background broadcast has no caller to report to, so any failure
            // is logged rather than crashing the whole process.
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            Log.e(tag, "Broadcast work failed", e)
        } finally {
            pendingResult.finish()
        }
    }
}
