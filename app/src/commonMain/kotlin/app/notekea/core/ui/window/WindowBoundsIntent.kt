package app.notekea.core.ui.window

import app.notekea.core.appearance.domain.WindowBounds

sealed interface WindowBoundsIntent {
    data class OnFloating(val bounds: WindowBounds) : WindowBoundsIntent

    data object OnMaximized : WindowBoundsIntent
}
