package app.notekea.core.ui.window

import app.notekea.core.appearance.domain.WindowBounds
import kotlinx.coroutines.CompletableDeferred

sealed interface WindowBoundsIntent {
    data class OnFloating(val bounds: WindowBounds) : WindowBoundsIntent

    data object OnMaximized : WindowBoundsIntent

    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : WindowBoundsIntent
}
