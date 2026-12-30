package app.notekea.core.ui.zoom

import app.notekea.core.appearance.domain.UiZoomLevels
import app.notekea.core.appearance.domain.UiZoomStore
import app.notekea.core.ui.mvi.BaseViewModel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class UiZoomViewModel(
    private val uiZoomStore: UiZoomStore
) : BaseViewModel<Float, UiZoomIntent, Nothing>(UiZoomLevels.DEFAULT) {

    private val saves = Mutex()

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

        when (intent) {
            UiZoomIntent.OnLarger -> change(UiZoomLevels.larger(scale))

            UiZoomIntent.OnSmaller -> change(UiZoomLevels.smaller(scale))

            UiZoomIntent.OnReset -> change(UiZoomLevels.DEFAULT)

            is UiZoomIntent.OnFlushRequest -> launchLogged(UNEXPECTED_ERROR_MESSAGE) {
                saves.withLock { intent.done.complete(Unit) }
            }
        }
    }

    private fun change(scale: Float) {
        isChanged = true
        reduce { scale }
        launchLogged(UNEXPECTED_ERROR_MESSAGE) { saves.withLock { uiZoomStore.setScale(scale) } }
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error with the window's zoom"
    }
}
