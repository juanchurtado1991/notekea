package app.notekea.core.ui.mvi

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

/** What fails is told, and never stops who called; a cancellation goes on. */
suspend fun guarded(onError: (Throwable) -> Unit, block: suspend () -> Unit) {
    try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        onError(throwable)
    }
}

/** One item that fails does not stop those after it. */
suspend fun <T> Flow<T>.collectGuarded(onError: (Throwable) -> Unit, action: suspend (T) -> Unit) = collect { item ->
    guarded(onError) { action(item) }
}
