package app.notekea.charts.presentation.view

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartNode
import app.notekea.charts.domain.ChartSide
import app.notekea.charts.domain.ChartSides

// How near, on screen, a dragged arrow's end snaps to a box.
private const val MAGNET = 28f

/** The four dots of [node] an arrow is drawn from, on screen, by side. */
internal fun joinHandles(node: ChartNode, view: ChartView): Map<ChartSide, Offset> =
    ChartSide.entries.associateWith { side ->
        val point = ChartSides.pointOf(node = node, side = side)
        view.screenOf(x = point.x, y = point.y)
    }

/**
 * An arrow dragged from [side] of [node]: its end snaps to the nearest side of a box it comes near, and let go there
 * it joins them by those sides; let go elsewhere, nothing.
 */
internal suspend fun AwaitPointerEventScope.join(
    down: PointerInputChange,
    node: ChartNode,
    side: ChartSide,
    chart: Chart,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit
) {
    val view = editing.view ?: return
    val start = joinHandles(node = node, view = view).getValue(side)
    var snapped: Pair<ChartNode, ChartSide>? = null

    drag(down = down) { _, _, position ->
        val at = view.canvasOf(screen = position)

        val target = ChartSides.nodeNear(
            chart = chart,
            x = at.x,
            y = at.y,
            reach = MAGNET / view.scale,
            except = node.id
        )

        snapped = target?.let {
            it to ChartSides.closestOf(node = it, x = at.x, y = at.y)
        }

        val end = snapped?.let { (box, toSide) ->
            joinHandles(node = box, view = view).getValue(toSide)
        }

        editing.joining = ChartJoin(
            start = start,
            end = end ?: position,
            target = target?.id
        )
    }

    val (target, toSide) = snapped ?: return
    onEdit(ChartEdit.Join(from = node.id, to = target.id, fromSide = side, toSide = toSide))
}
