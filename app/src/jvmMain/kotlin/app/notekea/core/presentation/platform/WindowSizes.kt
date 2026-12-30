package app.notekea.core.presentation.platform

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import app.notekea.core.appearance.domain.WindowBounds
import java.awt.GraphicsEnvironment
import java.awt.HeadlessException

class WindowSizes(private val usableArea: () -> DpSize?, private val screens: () -> List<DpRect> = { emptyList() }) {
    val initial: DpSize
        get() {
            val area = usableArea() ?: return WINDOW

            return DpSize(minOf(WINDOW.width, area.width), minOf(WINDOW.height, area.height))
        }

    fun opening(kept: WindowBounds?): WindowOpening {
        val isMaximized = kept?.isMaximized == true
        val centered = WindowPosition.Aligned(Alignment.Center)

        return WindowOpening(
            if (isMaximized) WindowPlacement.Maximized else WindowPlacement.Floating,
            kept?.let { sizeOf(it) } ?: initial,
            kept?.let { positionOf(it) } ?: centered
        )
    }

    private fun sizeOf(kept: WindowBounds): DpSize {
        val area = usableArea() ?: WINDOW

        return DpSize(
            kept.widthDp.dp.coerceIn(MINIMUM.width, maxOf(MINIMUM.width, area.width)),
            kept.heightDp.dp.coerceIn(MINIMUM.height, maxOf(MINIMUM.height, area.height))
        )
    }

    private fun positionOf(kept: WindowBounds): WindowPosition? {
        val x = kept.xDp?.dp ?: return null
        val y = kept.yDp?.dp ?: return null

        return WindowPosition.Absolute(x = x, y = y).takeIf {
            screens().any { it.shows(x, y) }
        }
    }

    private fun DpRect.shows(
        x: Dp,
        y: Dp
    ): Boolean = x + TITLE_BAR_GRIP in left..right && y + TITLE_BAR_GRIP in top..bottom

    companion object {
        val MINIMUM = DpSize(560.dp, 400.dp)
        private val TITLE_BAR_GRIP = 16.dp
        private val WINDOW = DpSize(1440.dp, 900.dp)

        val system = WindowSizes(::screenArea, ::connectedScreens)

        private fun screenArea(): DpSize? = try {
            val bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds
            DpSize(bounds.width.dp, bounds.height.dp)
        } catch (_: HeadlessException) {
            null
        }

        private fun connectedScreens(): List<DpRect> = try {
            GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.map { screen ->
                val bounds = screen.defaultConfiguration.bounds

                DpRect(
                    bounds.x.dp,
                    bounds.y.dp,
                    (bounds.x + bounds.width).dp,
                    (bounds.y + bounds.height).dp
                )
            }
        } catch (_: HeadlessException) {
            emptyList()
        }
    }
}
