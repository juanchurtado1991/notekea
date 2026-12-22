package app.notekea.core.domain

import kotlinx.coroutines.CoroutineDispatcher

/** Injected instead of `Dispatchers` so tests can replace them. */
interface AppDispatchers {
    val default: CoroutineDispatcher
    val io: CoroutineDispatcher
    val main: CoroutineDispatcher
}
