package app.notekea.charts.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** What a click touches on a chart, and where its arrows start and end. */
class ChartGeometryTest {
    private val chart = Chart(
        listOf(
            box("a", 0, 0),
            box("b", 0, 200),
            box("c", 400, 200)
        ),
        listOf(
            ChartEdge("ab", "a", "b"),
            ChartEdge("bc", "b", "c")
        )
    )

    @Test
    fun `an arrow leaves and reaches the sides of its boxes that face each other`() {
        val down = ChartGeometry.endsOf(
            chart,
            chart.edges[0]
        )

        val across = ChartGeometry.endsOf(
            chart,
            chart.edges[1]
        )

        val points = listOf(down?.start, down?.end, across?.start, across?.end).map { "${it?.x},${it?.y}" }

        val expected = listOf("100.0,70.0", "100.0,200.0", "200.0,235.0", "400.0,235.0")
        assertEquals(expected, points)
    }

    @Test
    fun `a click touches the box under it, else the arrow near it, else nothing`() {
        val box = ChartGeometry.nodeAt(chart, 50f, 30f)?.id
        val arrow = ChartGeometry.edgeAt(chart, 104f, 130f, 6f)?.id
        val nothing = ChartGeometry.edgeAt(chart, 300f, 30f, 6f)?.id

        assertEquals(
            listOf("a", "ab", null),
            listOf(box, arrow, nothing)
        )
    }

    private fun box(id: String, x: Int, y: Int) = ChartNode(id, id, x, y, 200, 70)
}
