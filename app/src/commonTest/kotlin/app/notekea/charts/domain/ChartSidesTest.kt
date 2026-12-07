package app.notekea.charts.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The four dots of a box, the magnet that snaps a dragged arrow to a box near it, and an arrow kept on its sides. */
class ChartSidesTest {
    private val step = box(id = "c1", x = 0, y = 0)
    private val decision = box(id = "c2", x = 400, y = 0)
    private val chart = Chart(
        nodes = listOf(step, decision),
        edges = emptyList()
    )

    @Test
    fun `a box's four dots are the middles of its sides`() {
        val dots = ChartSide.entries.map { ChartSides.pointOf(node = step, side = it) }

        assertEquals(
            expected = listOf(
                ChartGeometry.Point(x = 100f, y = 0f),
                ChartGeometry.Point(x = 200f, y = 35f),
                ChartGeometry.Point(x = 100f, y = 70f),
                ChartGeometry.Point(x = 0f, y = 35f)
            ),
            actual = dots
        )
    }

    @Test
    fun `an arrow's end snaps to a box it comes near, on its nearest side, never to its own`() {
        val near = ChartSides.nodeNear(chart = chart, x = 390f, y = 30f, reach = 20f, except = "c1")
        val far = ChartSides.nodeNear(chart = chart, x = 300f, y = 30f, reach = 20f, except = "c1")
        val own = ChartSides.nodeNear(chart = chart, x = 100f, y = 30f, reach = 20f, except = "c1")
        val side = ChartSides.closestOf(node = decision, x = 390f, y = 30f)

        assertEquals(
            expected = listOf(decision, null, null, ChartSide.LEFT),
            actual = listOf(near, far, own, side)
        )
    }

    @Test
    fun `an arrow joined by its sides is drawn from them, and written with them`() {
        val join = ChartEdit.Join(
            from = "c1",
            to = "c2",
            fromSide = ChartSide.BOTTOM,
            toSide = ChartSide.TOP
        )

        val joined = ChartEdits.of(chart = chart, edit = join)
        val edge = joined.edges.single()

        assertEquals(
            expected = listOf<Any?>(
                "bottom",
                "top",
                ChartGeometry.Ends(
                    start = ChartGeometry.Point(x = 100f, y = 70f),
                    end = ChartGeometry.Point(x = 500f, y = 0f)
                )
            ),
            actual = listOf(
                edge.fromSide,
                edge.toSide,
                ChartGeometry.endsOf(chart = joined, edge = edge)
            )
        )
    }

    private fun box(id: String, x: Int, y: Int) =
        ChartNode(id = id, text = id, x = x, y = y, width = 200, height = 70)
}
