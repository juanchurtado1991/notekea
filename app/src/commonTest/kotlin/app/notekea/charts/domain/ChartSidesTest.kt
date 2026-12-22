package app.notekea.charts.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The four dots of a box, the magnet that snaps a dragged arrow to a box near it, and an arrow kept on its sides. */
class ChartSidesTest {
    private val step = box("c1", 0, 0)
    private val decision = box("c2", 400, 0)
    private val chart = Chart(
        listOf(step, decision),
        emptyList()
    )

    @Test
    fun `a box's four dots are the middles of its sides`() {
        val dots = ChartSide.entries.map { ChartSides.pointOf(step, it) }

        assertEquals(
            listOf(
                ChartGeometry.Point(100f, 0f),
                ChartGeometry.Point(200f, 35f),
                ChartGeometry.Point(100f, 70f),
                ChartGeometry.Point(0f, 35f)
            ),
            dots
        )
    }

    @Test
    fun `an arrow's end snaps to a box it comes near, on its nearest side, never to its own`() {
        val near = ChartSides.nodeNear(chart, 390f, 30f, 20f, "c1")
        val far = ChartSides.nodeNear(chart, 300f, 30f, 20f, "c1")
        val own = ChartSides.nodeNear(chart, 100f, 30f, 20f, "c1")
        val side = ChartSides.closestOf(decision, 390f, 30f)

        assertEquals(
            listOf(decision, null, null, ChartSide.LEFT),
            listOf(near, far, own, side)
        )
    }

    @Test
    fun `an arrow joined by its sides is drawn from them, and written with them`() {
        val join = ChartEdit.Join(
            "c1",
            "c2",
            ChartSide.BOTTOM,
            ChartSide.TOP
        )

        val joined = ChartEdits.of(chart, join)
        val edge = joined.edges.single()

        assertEquals(
            listOf<Any?>(
                "bottom",
                "top",
                ChartGeometry.Ends(
                    ChartGeometry.Point(100f, 70f),
                    ChartGeometry.Point(500f, 0f)
                )
            ),
            listOf(
                edge.fromSide,
                edge.toSide,
                ChartGeometry.endsOf(joined, edge)
            )
        )
    }

    private fun box(id: String, x: Int, y: Int) = ChartNode(id, id, x, y, 200, 70)
}
