package app.notekea.core.presentation.platform

import app.notekea.core.appearance.domain.UiZoomLevels
import app.notekea.core.appearance.domain.UiZoomStore
import app.notekea.core.presentation.BaseViewModel

class UiZoomViewModel(
    private val uiZoomStore: UiZoomStore
) : BaseViewModel<Float, UiZoomIntent, Nothing>(UiZoomLevels.DEFAULT) {

    // A zoom chosen before the kept one loaded stays: the load never overwrites it.
    private var isChanged = false

    init {
        launchLogged(UNEXPECTED_ERROR_MESSAGE) {
            val kept = uiZoomStore.scale()
            if (!isChanged) reduce { kept }
        }
    }

    override fun handleIntent(intent: UiZoomIntent) {
        val scale = state.value

        val newScale = when (intent) {
            UiZoomIntent.OnLarger -> UiZoomLevels.larger(scale)
            UiZoomIntent.OnSmaller -> UiZoomLevels.smaller(scale)
            UiZoomIntent.OnReset -> UiZoomLevels.DEFAULT
        }

        change(newScale)
    }

    private fun change(scale: Float) {
        isChanged = true
        reduce { scale }
        launchLogged(UNEXPECTED_ERROR_MESSAGE) { uiZoomStore.setScale(scale) }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error with the window's zoom"
    }
}
