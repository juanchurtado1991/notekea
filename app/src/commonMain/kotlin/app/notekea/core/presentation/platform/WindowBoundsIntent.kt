package app.notekea.core.presentation.platform

import app.notekea.core.appearance.domain.WindowBounds

sealed interface WindowBoundsIntent {
    /** [bounds] are the window's own size and position. */
    data class OnFloating(val bounds: WindowBounds) : WindowBoundsIntent

    /** Its size is the screen's now, so the kept bounds stay as they are. */
    data object OnMaximized : WindowBoundsIntent
}
