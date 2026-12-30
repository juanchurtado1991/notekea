package app.notekea.feature.charts.presentation.view

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import app.notekea.core.common.Point
import app.notekea.core.common.toggled
import app.notekea.feature.charts.domain.Chart
import app.notekea.feature.charts.domain.ChartEdge
import app.notekea.feature.charts.domain.ChartGeometry
import app.notekea.feature.charts.domain.ChartNode
import app.notekea.feature.charts.domain.ChartNodeKind
import app.notekea.feature.charts.domain.ChartShape

@Stable
internal class ChartEditing(private val chart: () -> Chart) {
    var view by mutableStateOf<ChartView?>(null)
        private set
    var chosen by mutableStateOf<Set<String>>(emptySet())
    var writing by mutableStateOf<String?>(null)
    var joining by mutableStateOf<ChartJoin?>(null)
    var framing by mutableStateOf<Rect?>(null)
    var dropping by mutableStateOf<Pair<ChartShape, Offset>?>(null)
    var copied: Pair<List<ChartNode>, List<ChartEdge>>? = null

    private var lastTap = 0L
    private var density = 1f
    private var lastTapped: String? = null

    fun fit(size: Size, density: Float) {
        if (view != null || size.width <= 0f) return
        this.density = density

        view = ChartView.fitting(
            ChartGeometry.boundsOf(chart()),
            size,
            FIT_PADDING * density,
            MIN_SCALE * density,
            density
        )
    }

    fun endDrag() {
        joining = null
        framing = null
    }

    fun click(at: Long, doubleTap: Long, isAdding: Boolean, id: String?) {
        val isSecond =
            id != null &&
                id == lastTapped &&
                at - lastTap <= doubleTap

        writing = id.takeIf {
            isSecond && isWritable(id)
        }

        chosen = when {
            id == null -> if (isAdding) chosen else emptySet()
            isAdding -> chosen.toggled(id)
            id in chosen -> chosen
            else -> setOf(id)
        }

        lastTap = at
        lastTapped = id
    }

    fun chooseIn(frame: Rect, isAdding: Boolean) {
        val canvas = view ?: return
        val start = canvas.canvasOf(frame.topLeft)
        val end = canvas.canvasOf(frame.bottomRight)

        val inside = chart().nodes.filter { node ->
            node.x >= start.x &&
                node.y >= start.y &&
                node.x + node.width <= end.x &&
                node.y + node.height <= end.y
        }

        val ids = inside.map { it.id }.toSet()
        chosen = if (isAdding) chosen + ids else ids
    }

    private fun isWritable(id: String): Boolean {
        val node = chart().nodeOf(id) ?: return true
        return node.kind == ChartNodeKind.TEXT
    }

    fun chooseAll() {
        chosen = chart().nodes.map { it.id }.toSet()
    }

    fun pan(by: Offset) {
        val current = view ?: return
        view = current.copy(current.offset + by)
    }

    fun zoom(by: Float, around: Offset) {
        val current = view ?: return
        val scale = (current.scale * by).coerceIn(MIN_SCALE * density..MAX_SCALE * density)
        val kept = current.canvasOf(around)

        view = ChartView(Offset(around.x - kept.x * scale, around.y - kept.y * scale), scale)
    }

    fun middleOf(size: Size): Point? = view?.canvasOf(Offset(size.width / 2, size.height / 2))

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
