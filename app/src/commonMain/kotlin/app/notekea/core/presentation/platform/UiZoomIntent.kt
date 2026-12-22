package app.notekea.core.presentation.platform

sealed interface UiZoomIntent {
    data object OnLarger : UiZoomIntent

    data object OnSmaller : UiZoomIntent

    data object OnReset : UiZoomIntent
}
