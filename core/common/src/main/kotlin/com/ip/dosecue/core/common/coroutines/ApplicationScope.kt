package com.ip.dosecue.core.common.coroutines

import javax.inject.Qualifier

/**
 * A [kotlinx.coroutines.CoroutineScope] that lives as long as the process.
 *
 * Used for work that must outlive a screen, such as re-scheduling alarms or finishing work started
 * by a [android.content.BroadcastReceiver] via `goAsync()`. Prefer this over creating ad-hoc
 * `CoroutineScope(Dispatchers.IO)` instances, which are untracked and can't be replaced in tests.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
