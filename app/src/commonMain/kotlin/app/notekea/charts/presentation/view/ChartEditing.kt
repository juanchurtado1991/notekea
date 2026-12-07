package app.notekea.charts.presentation.view

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdge
import app.notekea.charts.domain.ChartGeometry
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartNodeKind
import app.notekea.charts.domain.ChartShape

/**
 * What the editor of one chart holds while it shows, none of it saved: where the canvas is ([view]), the boxes and
 * arrows chosen, what is being written in, a join or a frame being drawn, and the boxes copied.
 */
@Stable
internal class ChartEditing(private val chart: () -> Chart) {
    var view by mutableStateOf<ChartView?>(value = null)
        private set
    var chosen by mutableStateOf<Set<String>>(value = emptySet())
    var writing by mutableStateOf<String?>(value = null)
    var joining by mutableStateOf<ChartJoin?>(value = null)
    var framing by mutableStateOf<Rect?>(value = null)
    var dropping by mutableStateOf<Pair<ChartShape, Offset>?>(value = null)
    var copied: Pair<List<ChartNode>, List<ChartEdge>>? = null

    private var lastTap = 0L
    private var density = 1f
    private var lastTapped: String? = null

    /**
     * The whole chart in view the first time the canvas has a size, at most at its own size on a screen of [density]
     * (a canvas unit a dp, so boxes and their words keep their proportions), never zoomed out past the least scale.
     */
    fun fit(size: Size, density: Float) {
        if (view != null || size.width <= 0f) return
        this.density = density

        view = ChartView.fitting(
            frame = ChartGeometry.boundsOf(chart = chart()),
            size = size,
            padding = FIT_PADDING * density,
            least = MIN_SCALE * density,
            most = density
        )
    }

    /** A drag ended, let go or cancelled: no join or frame is left drawn. */
    fun endDrag() {
        joining = null
        framing = null
    }

    /**
     * [id] clicked at [at]: added to what is chosen, or taken out of it, when [isAdding]; else chosen alone, unless
     * it is chosen already (a drag then moves all that is). The same one clicked again within [doubleTap] is
     * written in.
     */
    fun click(at: Long, doubleTap: Long, isAdding: Boolean, id: String?) {
        val isSecond =
            id != null &&
                id == lastTapped &&
                at - lastTap <= doubleTap

        writing = id.takeIf {
            isSecond && isWritable(id = id)
        }

        chosen = when {
            id == null -> if (isAdding) chosen else emptySet()
            isAdding -> if (id in chosen) chosen - id else chosen + id
            id in chosen -> chosen
            else -> setOf(id)
        }

        lastTap = at
        lastTapped = id
    }

    /** The boxes inside [frame], on screen, chosen; with [isAdding], beside what was chosen. */
    fun chooseIn(frame: Rect, isAdding: Boolean) {
        val canvas = view ?: return
        val start = canvas.canvasOf(screen = frame.topLeft)
        val end = canvas.canvasOf(screen = frame.bottomRight)

        val inside = chart().nodes.filter { node ->
            node.x >= start.x &&
                node.y >= start.y &&
                node.x + node.width <= end.x &&
                node.y + node.height <= end.y
        }

        val ids = inside.map { it.id }.toSet()
        chosen = if (isAdding) chosen + ids else ids
    }

    // Words go in a text box or on an arrow; a file's, link's or group's box shows what it points to.
    private fun isWritable(id: String): Boolean {
        val node = chart().nodeOf(id = id) ?: return true
        return node.kind == ChartNodeKind.TEXT
    }

    fun chooseAll() {
        chosen = chart().nodes.map { it.id }.toSet()
    }

    fun pan(by: Offset) {
        val current = view ?: return
        view = current.copy(offset = current.offset + by)
    }

    fun zoom(by: Float, around: Offset) {
        val current = view ?: return
        val scale = (current.scale * by).coerceIn(range = MIN_SCALE * density..MAX_SCALE * density)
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

    /** The chosen boxes, and the arrows between them, kept to paste. */
    fun copy() {
        val current = chart()

        val nodes = current.nodes.filter {
            it.id in chosen
        }

        val ids = nodes.map { it.id }.toSet()

        val edges = current.edges.filter {
            it.from in ids && it.to in ids
        }

        copied = (nodes to edges).takeIf { nodes.isNotEmpty() }
    }

    /** Nothing chosen: after its boxes or arrows are taken out. */
    fun release() {
        chosen = emptySet()
        writing = null
    }

    private companion object {
        const val FIT_PADDING = 48f
        const val MIN_SCALE = 0.25f
        const val MAX_SCALE = 3f
    }
}
