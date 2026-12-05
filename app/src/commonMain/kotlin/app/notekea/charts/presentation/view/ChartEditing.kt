package app.notekea.charts.presentation.view

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartGeometry

private const val FIT_PADDING = 48f

/**
 * What the editor of one chart holds while it shows, none of it saved: where the canvas is ([view]), the box or arrow
 * chosen, the box being written in, and the pointer of a join being drawn.
 */
@Stable
internal class ChartEditing(private val chart: () -> Chart) {
    var view by mutableStateOf<ChartView?>(value = null)
        private set
    var chosen by mutableStateOf<String?>(value = null)
        private set
    var writing by mutableStateOf<String?>(value = null)
    var joining by mutableStateOf<Offset?>(value = null)

    private var lastTap = 0L
    private var lastTapped: String? = null

    /** The whole chart in view the first time the canvas has a size. */
    fun fit(size: Size) {
        if (view != null || size.width <= 0f) return

        view = ChartView.fitting(
            frame = ChartGeometry.boundsOf(chart = chart()),
            size = size,
            padding = FIT_PADDING
        )
    }

    /** [id] chosen by a click at [at]; the same box clicked again within [doubleTap] is written in. */
    fun choose(at: Long, doubleTap: Long, id: String?) {
        val isSecond =
            id != null &&
                id == lastTapped &&
                at - lastTap <= doubleTap

        val isBox = id != null && chart().nodeOf(id = id) != null
        writing = if (isSecond && isBox) id else null
        chosen = id
        lastTap = at
        lastTapped = id
    }

    fun pan(by: Offset) {
        val current = view ?: return
        view = current.copy(offset = current.offset + by)
    }

    fun zoom(by: Float, around: Offset, range: ClosedFloatingPointRange<Float>) {
        val current = view ?: return
        val scale = (current.scale * by).coerceIn(range = range)
        val kept = current.canvasOf(screen = around)

        view = ChartView(
            offset = Offset(
                x = around.x - kept.x * scale,
                y = around.y - kept.y * scale
            ),
            scale = scale
        )
    }

    /** The middle of the canvas as it shows in [size], where a new box goes. */
    fun middleOf(size: Size): ChartGeometry.Point? = view?.canvasOf(
        screen = Offset(
            x = size.width / 2,
            y = size.height / 2
        )
    )

    /** Nothing chosen: after its box or arrow is taken out. */
    fun release() {
        chosen = null
        writing = null
    }
}
