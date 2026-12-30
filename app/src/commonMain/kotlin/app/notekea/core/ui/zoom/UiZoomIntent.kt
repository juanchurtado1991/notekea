package app.notekea.core.ui.zoom

sealed interface UiZoomIntent {
    data object OnLarger : UiZoomIntent

    data object OnSmaller : UiZoomIntent

    data object OnReset : UiZoomIntent
}
