package app.notekea.core.ui.window

import app.notekea.core.appearance.domain.WindowBounds
import app.notekea.core.appearance.domain.WindowBoundsStore
import app.notekea.core.ui.mvi.BaseViewModel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class WindowBoundsViewModel(
    private val windowBoundsStore: WindowBoundsStore
) : BaseViewModel<WindowBoundsState, WindowBoundsIntent, Nothing>(WindowBoundsState()) {

    private val saves = Mutex()

    init {
        launchLogged(UNEXPECTED_ERROR_MESSAGE) {
            val kept = windowBoundsStore.bounds()
            reduce { state -> state.copy(state.bounds ?: kept) }
        }
    }

    override fun handleIntent(intent: WindowBoundsIntent) {
        when (intent) {
            is WindowBoundsIntent.OnFloating -> {
                keep(intent.bounds.copy(isMaximized = false))
            }

            WindowBoundsIntent.OnMaximized -> {
                state.value.bounds?.let { keep(it.copy(isMaximized = true)) }
            }

            is WindowBoundsIntent.OnFlushRequest -> {
                launchLogged(UNEXPECTED_ERROR_MESSAGE) {
                    saves.withLock { intent.done.complete(Unit) }
                }
            }
        }
    }

    private fun keep(bounds: WindowBounds) {
        reduce { it.copy(bounds) }
        launchLogged(UNEXPECTED_ERROR_MESSAGE) { saves.withLock { windowBoundsStore.save(bounds) } }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error keeping the window's size"
    }
}
