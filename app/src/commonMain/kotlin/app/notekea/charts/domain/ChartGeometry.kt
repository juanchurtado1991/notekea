package app.notekea.charts.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Where a chart's parts are, in the canvas's units: what a point touches, and where an arrow starts and ends. */
object ChartGeometry {
    /** The box at [x], [y], the topmost (drawn last) when boxes overlap; a group only by its frame's label. */
    fun nodeAt(chart: Chart, x: Float, y: Float): ChartNode? = chart.nodes.lastOrNull { node ->
        node.kind != ChartNodeKind.GROUP && contains(node = node, x = x, y = y)
    }

    /** The arrow passing within [reach] of [x], [y], if a box is not there first. */
    fun edgeAt(
        chart: Chart,
        x: Float,
        y: Float,
        reach: Float
    ): ChartEdge? = chart.edges.firstOrNull { edge ->
        val ends = endsOf(chart = chart, edge = edge) ?: return@firstOrNull false
        distance(x = x, y = y, ends = ends) <= reach
    }

    /**
     * Where [edge] leaves its first box and reaches its second: on the sides it names, else each on the side facing
     * the other; null if a box is gone.
     */
    fun endsOf(chart: Chart, edge: ChartEdge): Ends? {
        val from = chart.nodeOf(id = edge.from) ?: return null
        val to = chart.nodeOf(id = edge.to) ?: return null
        val fromSide = ChartSide.of(written = edge.fromSide)
        val toSide = ChartSide.of(written = edge.toSide)

        val start = fromSide?.let { ChartSides.pointOf(node = from, side = it) }
            ?: sideOf(node = from, toward = to)

        val end = toSide?.let { ChartSides.pointOf(node = to, side = it) }
            ?: sideOf(node = to, toward = from)

        return Ends(start = start, end = end)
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
            }
            .toFloat()

        val bottom = chart
            .nodes
            .maxOf {
                it.y + it.height
            }
            .toFloat()

        return Frame(left = left, top = top, right = right, bottom = bottom)
    }

    private fun contains(node: ChartNode, x: Float, y: Float): Boolean =
        x >= node.x &&
            x <= node.x + node.width &&
            y >= node.y &&
            y <= node.y + node.height

    // The middle of the side of [node] that faces [toward]'s middle: left or right when they are wider apart than
    // high, else top or bottom.
    private fun sideOf(node: ChartNode, toward: ChartNode): Point {
        val middle = middleOf(node = node)
        val other = middleOf(node = toward)
        val isAcross = abs(other.x - middle.x) > abs(other.y - middle.y)
        val halfWidth = node.width / 2f
        val halfHeight = node.height / 2f

        return when {
            isAcross && other.x > middle.x -> Point(middle.x + halfWidth, middle.y)
            isAcross -> Point(middle.x - halfWidth, middle.y)
            other.y > middle.y -> Point(middle.x, middle.y + halfHeight)
            else -> Point(middle.x, middle.y - halfHeight)
        }
    }

    private fun middleOf(
        node: ChartNode
    ): Point = Point(node.x + node.width / 2f, node.y + node.height / 2f)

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
        left = 0f,
        top = 0f,
        right = ChartLayout.WIDTH.toFloat(),
        bottom = ChartLayout.HEIGHT.toFloat()
    )

    /** A point of the canvas. */
    data class Point(
        val x: Float,
        val y: Float
    )

    /** Where an arrow starts and where its head is. */
    data class Ends(
        val start: Point,
        val end: Point
    )

    /** A frame of the canvas. */
    data class Frame(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    )
}
