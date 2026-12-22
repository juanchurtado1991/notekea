package app.notekea.charts.presentation.view

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import app.notekea.charts.domain.ChartGeometry
import app.notekea.charts.domain.ChartNode
import app.notekea.core.domain.Point

/** How the canvas shows on screen: its point at the screen's [offset], drawn [scale] times its size. */
internal data class ChartView(
    val offset: Offset,
    val scale: Float
) {
    fun screenOf(x: Float, y: Float): Offset = Offset(
        offset.x + x * scale,
        offset.y + y * scale
    )

    /** Where [node]'s frame is on screen. */
    fun rectOf(node: ChartNode): Rect = Rect(
        screenOf(node.x.toFloat(), node.y.toFloat()),
        Size(node.width * scale, node.height * scale)
    )

    fun canvasOf(screen: Offset): Point = Point(
        (screen.x - offset.x) / scale,
        (screen.y - offset.y) / scale
    )

    companion object {
        /**
         * The view that shows all of [frame] in [size], [padding] around it, never larger than [most] (its own size,
         * a canvas unit a screen's dp) nor smaller than [least]: a chart too big for that shows its middle.
         */
        fun fitting(
            frame: ChartGeometry.Frame,
            size: Size,
            padding: Float,
            least: Float = 0f,
            most: Float = 1f
        ): ChartView {
            val width = (frame.right - frame.left).coerceAtLeast(1f)
            val height = (frame.bottom - frame.top).coerceAtLeast(1f)
            val roomX = (size.width - padding * 2).coerceAtLeast(1f)
            val roomY = (size.height - padding * 2).coerceAtLeast(1f)

            val scale = minOf(roomX / width, roomY / height, most).coerceAtLeast(least)

            val left = (size.width - width * scale) / 2 - frame.left * scale
            val top = (size.height - height * scale) / 2 - frame.top * scale

            return ChartView(
                Offset(left, top),
                scale
            )
        }
    }
}
