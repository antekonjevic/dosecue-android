package com.ip.dosecue.core.common.coroutines

import javax.inject.Qualifier

/**
 * Injects a [kotlinx.coroutines.CoroutineDispatcher] by role instead of hardcoding
 * `Dispatchers.IO`, so tests can substitute a test dispatcher.
 *
 * ```
 * class Exporter @Inject constructor(@Dispatcher(IO) private val io: CoroutineDispatcher)
 * ```
 */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class Dispatcher(val dispatcher: DoseCueDispatchers)

enum class DoseCueDispatchers {
    Default,
    IO,
}
