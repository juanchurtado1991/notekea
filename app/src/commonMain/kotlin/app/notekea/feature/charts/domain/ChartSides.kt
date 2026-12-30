package app.notekea.feature.charts.domain

import app.notekea.core.common.Point
import kotlin.math.max
import kotlin.math.sqrt

object ChartSides {
    fun pointOf(node: ChartNode, side: ChartSide): Point {
        val middleX = node.x + node.width / 2f
        val middleY = node.y + node.height / 2f

        return when (side) {
            ChartSide.TOP -> {
                Point(middleX, node.y.toFloat())
            }

            ChartSide.RIGHT -> {
                Point((node.x + node.width).toFloat(), middleY)
            }

            ChartSide.BOTTOM -> {
                Point(middleX, (node.y + node.height).toFloat())
            }

            ChartSide.LEFT -> {
                Point(node.x.toFloat(), middleY)
            }
        }
    }

    fun closestOf(
        node: ChartNode,
        x: Float,
        y: Float
    ): ChartSide = ChartSide.entries.minBy { side ->
        val point = pointOf(node, side)

        distance(x - point.x, y - point.y)
    }

    fun nodeNear(chart: Chart, x: Float, y: Float, reach: Float, except: String): ChartNode? = chart
        .nodes
        .filter {
            it.id != except && it.kind != ChartNodeKind.GROUP
        }.map {
            it to gapOf(it, x, y)
        }.filter { (_, gap) -> gap <= reach }
        .minByOrNull { (_, gap) -> gap }
        ?.first

    private fun gapOf(node: ChartNode, x: Float, y: Float): Float {
        val dx = max(max(node.x - x, 0f), x - (node.x + node.width))
        val dy = max(max(node.y - y, 0f), y - (node.y + node.height))
        return distance(dx, dy)
    }

    private fun distance(x: Float, y: Float): Float = sqrt(x * x + y * y)
}
