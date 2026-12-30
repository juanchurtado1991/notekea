package app.notekea.core.ui.zoom

import kotlinx.coroutines.CompletableDeferred

sealed interface UiZoomIntent {
    data object OnLarger : UiZoomIntent

    data object OnSmaller : UiZoomIntent

    data object OnReset : UiZoomIntent

    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : UiZoomIntent
}
