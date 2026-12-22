package app.notekea.charts.domain

import app.notekea.core.domain.Point
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Where a chart's parts are, in the canvas's units: what a point touches, and where an arrow starts and ends. */
object ChartGeometry {
    /** The box at [x], [y], the topmost (drawn last) when boxes overlap; a group only by its frame's label. */
    fun nodeAt(chart: Chart, x: Float, y: Float): ChartNode? = chart.nodes.lastOrNull { node ->
        node.kind != ChartNodeKind.GROUP && contains(node, x, y)
    }

    /** The arrow passing within [reach] of [x], [y], if a box is not there first. */
    fun edgeAt(
        chart: Chart,
        x: Float,
        y: Float,
        reach: Float
    ): ChartEdge? = chart.edges.firstOrNull { edge ->
        val ends = endsOf(chart, edge) ?: return@firstOrNull false
        distance(x = x, y = y, ends = ends) <= reach
    }

    /**
     * Where [edge] leaves its first box and reaches its second: on the sides it names, else each on the side facing
     * the other; null if a box is gone.
     */
    fun endsOf(chart: Chart, edge: ChartEdge): Ends? {
        val from = chart.nodeOf(edge.from) ?: return null
        val to = chart.nodeOf(edge.to) ?: return null
        val fromSide = ChartSide.of(edge.fromSide)
        val toSide = ChartSide.of(edge.toSide)

        val start = fromSide?.let { ChartSides.pointOf(from, it) }
            ?: sideOf(from, to)

        val end = toSide?.let { ChartSides.pointOf(to, it) }
            ?: sideOf(to, from)

        return Ends(start, end)
    }

    /** The smallest frame around every box; an empty chart's is a box's size at the origin. */
    fun boundsOf(chart: Chart): Frame {
        if (chart.nodes.isEmpty()) return EMPTY
        val left = chart.nodes.minOf { it.x }.toFloat()
        val top = chart.nodes.minOf { it.y }.toFloat()

        val right = chart
            .nodes
            .maxOf {
                it.x + it.width
            }.toFloat()

        val bottom = chart
            .nodes
            .maxOf {
                it.y + it.height
            }.toFloat()

        return Frame(left, top, right, bottom)
    }

    private fun contains(node: ChartNode, x: Float, y: Float): Boolean =
        x >= node.x &&
            x <= node.x + node.width &&
            y >= node.y &&
            y <= node.y + node.height

    // The middle of the side of [node] that faces [toward]'s middle: left or right when they are wider apart than
    // high, else top or bottom.
    private fun sideOf(node: ChartNode, toward: ChartNode): Point {
        val dx = (toward.x + toward.width / 2f) - (node.x + node.width / 2f)
        val dy = (toward.y + toward.height / 2f) - (node.y + node.height / 2f)
        val isAcross = abs(dx) > abs(dy)

        val side = when {
            isAcross && dx > 0 -> ChartSide.RIGHT
            isAcross -> ChartSide.LEFT
            dy > 0 -> ChartSide.BOTTOM
            else -> ChartSide.TOP
        }

        return ChartSides.pointOf(node, side)
    }

    // The distance from a point to the segment between [ends].
    private fun distance(x: Float, y: Float, ends: Ends): Float {
        val dx = ends.end.x - ends.start.x
        val dy = ends.end.y - ends.start.y
        val length = dx * dx + dy * dy

        val along = if (length == 0f) {
            0f
        } else {
            ((x - ends.start.x) * dx + (y - ends.start.y) * dy) / length
        }

        val t = min(1f, max(0f, along))
        val px = ends.start.x + t * dx - x
        val py = ends.start.y + t * dy - y
        return sqrt(px * px + py * py)
    }

    private val EMPTY = Frame(
        0f,
        0f,
        ChartLayout.WIDTH.toFloat(),
        ChartLayout.HEIGHT.toFloat()
    )

    /** Where an arrow starts and where its head is. */
    data class Ends(
        val start: Point,
        val end: Point
    )

    data class Frame(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    )
}
