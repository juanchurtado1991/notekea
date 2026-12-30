package app.notekea.core.ui.window

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.awtEventOrNull
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import app.notekea.core.designsystem.platform.TitleBarSpace

object MacTitleBar {
    private const val FULL_CONTENT = "apple.awt.fullWindowContent"
    private const val TRANSPARENT = "apple.awt.transparentTitleBar"
    private const val DOUBLE_CLICK = 2
    private const val TITLE_VISIBLE = "apple.awt.windowTitleVisible"
    private val HEIGHT = 28.dp
    private val LIGHTS_WIDTH = 76.dp

    @Composable
    fun FrameWindowScope.rememberTitleBar(state: WindowState): TitleBarSpace {
        val scope = this

        return remember(scope) {
            window.rootPane.putClientProperty(FULL_CONTENT, true)
            window.rootPane.putClientProperty(TRANSPARENT, true)
            window.rootPane.putClientProperty(TITLE_VISIBLE, false)

            TitleBarSpace(
                HEIGHT,
                LIGHTS_WIDTH,
                { modifier ->
                    scope.WindowDraggableArea(modifier) {
                        TitleBarZoom({ state.toggleZoom() })
                    }
                }
            )
        }
    }

    /** Consumes nothing: the window's drag only starts on a press no one consumed. */
    @Composable
    internal fun TitleBarZoom(onZoom: () -> Unit) {
        Box(
            Modifier.fillMaxSize().pointerInput(onZoom) {
                awaitEachGesture {
                    awaitFirstDown(false)
                    if (currentEvent.awtEventOrNull?.clickCount == DOUBLE_CLICK) onZoom()
                }
            }
        )
    }

    private fun WindowState.toggleZoom() {
        placement = if (placement == WindowPlacement.Maximized) {
            WindowPlacement.Floating
        } else {
            WindowPlacement.Maximized
        }
    }
}
