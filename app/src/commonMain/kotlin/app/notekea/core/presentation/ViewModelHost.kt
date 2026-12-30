package app.notekea.core.presentation

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow

interface ViewModelHost<S, E> {
    val state: StateFlow<S>

    fun reduce(transform: (S) -> S)

    fun emit(effect: E)

    fun launch(onError: ((Throwable) -> Unit)? = null, block: suspend () -> Unit): Job
}
