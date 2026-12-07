package app.notekea.charts.domain

import kotlin.math.max
import kotlin.math.sqrt

/** The four points of a box an arrow is drawn from, and the box a dragged arrow's end is drawn to, as by a magnet. */
object ChartSides {
    /** The middle of [side] of [node]. */
    fun pointOf(node: ChartNode, side: ChartSide): ChartGeometry.Point {
        val middleX = node.x + node.width / 2f
        val middleY = node.y + node.height / 2f

        return when (side) {
            ChartSide.TOP -> {
                ChartGeometry.Point(
                    x = middleX,
                    y = node.y.toFloat()
                )
            }

            ChartSide.RIGHT -> {
                ChartGeometry.Point(
                    x = (node.x + node.width).toFloat(),
                    y = middleY
                )
            }

            ChartSide.BOTTOM -> {
                ChartGeometry.Point(
                    x = middleX,
                    y = (node.y + node.height).toFloat()
                )
            }

            ChartSide.LEFT -> {
                ChartGeometry.Point(
                    x = node.x.toFloat(),
                    y = middleY
                )
            }
        }
    }

    /** The side of [node] whose middle is nearest [x], [y]. */
    fun closestOf(
        node: ChartNode,
        x: Float,
        y: Float
    ): ChartSide = ChartSide.entries.minBy { side ->
        val point = pointOf(node = node, side = side)

        distance(
            x = x - point.x,
            y = y - point.y
        )
    }

    /**
     * The box [x], [y] is in or within [reach] of, the nearest, other than [except]: where a dragged arrow's end
     * snaps; a group never.
     */
    fun nodeNear(chart: Chart, x: Float, y: Float, reach: Float, except: String): ChartNode? = chart
        .nodes
        .filter {
            it.id != except && it.kind != ChartNodeKind.GROUP
        }
        .map {
            it to gapOf(node = it, x = x, y = y)
        }
        .filter { (_, gap) -> gap <= reach }
        .minByOrNull { (_, gap) -> gap }
        ?.first

    // How far [x], [y] is from [node]'s frame: none inside it.
    private fun gapOf(node: ChartNode, x: Float, y: Float): Float {
        val dx = max(max(node.x - x, 0f), x - (node.x + node.width))
        val dy = max(max(node.y - y, 0f), y - (node.y + node.height))
        return distance(x = dx, y = dy)
    }

    private fun distance(x: Float, y: Float): Float = sqrt(x * x + y * y)
}
