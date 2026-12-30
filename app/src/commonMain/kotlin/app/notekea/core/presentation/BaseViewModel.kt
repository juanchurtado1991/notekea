package app.notekea.core.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

abstract class BaseViewModel<S, I, E>(initialState: S) : ViewModel() {
    private val effectChannel = Channel<E>(Channel.BUFFERED)
    private val mutableState = MutableStateFlow(initialState)

    protected val logger: Logger = Logger.withTag(this::class.simpleName.orEmpty())

    val effects: Flow<E> = effectChannel.receiveAsFlow()
    val state: StateFlow<S> = mutableState.asStateFlow()

    fun onIntent(intent: I) {
        IntentTrail.record(this, intent)
        handleIntent(intent)
    }

    protected abstract fun handleIntent(intent: I)

    protected fun emit(effect: E) {
        effectChannel.trySend(effect)
    }

    protected fun launchGuarded(onError: (Throwable) -> Unit, block: suspend () -> Unit): Job = viewModelScope.launch {
        try {
            block()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Throwable) {
            onError(throwable)
        }
    }

    protected fun launchLogged(
        message: String,
        severity: Severity = Severity.Error,
        block: suspend () -> Unit
    ): Job = launchGuarded(
        {
            logger.log(severity, logger.tag, it, message)
        },
        block
    )

    protected fun hostOf(onUnhandled: (Throwable) -> Unit): ViewModelHost<S, E> = object : ViewModelHost<S, E> {
        override val state: StateFlow<S> get() = this@BaseViewModel.state

        override fun reduce(transform: (S) -> S) = this@BaseViewModel.reduce(transform)

        override fun emit(effect: E) = this@BaseViewModel.emit(effect)

        override fun launch(
            onError: ((Throwable) -> Unit)?,
            block: suspend () -> Unit
        ): Job = launchGuarded(onError ?: onUnhandled, block)
    }

    protected fun reduce(transform: (S) -> S) {
        mutableState.update(transform)
    }
}
