package app.notekea.charts.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** What a click touches on a chart, and where its arrows start and end. */
class ChartGeometryTest {
    private val chart = Chart(
        nodes = listOf(
            box(id = "a", x = 0, y = 0),
            box(id = "b", x = 0, y = 200),
            box(id = "c", x = 400, y = 200)
        ),
        edges = listOf(
            ChartEdge(id = "ab", from = "a", to = "b"),
            ChartEdge(id = "bc", from = "b", to = "c")
        )
    )

    @Test
    fun `an arrow leaves and reaches the sides of its boxes that face each other`() {
        val down = ChartGeometry.endsOf(
            chart = chart,
            edge = chart.edges[0]
        )

        val across = ChartGeometry.endsOf(
            chart = chart,
            edge = chart.edges[1]
        )

        val points =
            listOf(down?.start, down?.end, across?.start, across?.end).map { "${it?.x},${it?.y}" }

        val expected = listOf("100.0,70.0", "100.0,200.0", "200.0,235.0", "400.0,235.0")
        assertEquals(expected = expected, actual = points)
    }

    @Test
    fun `a click touches the box under it, else the arrow near it, else nothing`() {
        val box = ChartGeometry.nodeAt(chart = chart, x = 50f, y = 30f)?.id
        val arrow = ChartGeometry.edgeAt(chart = chart, x = 104f, y = 130f, reach = 6f)?.id
        val nothing = ChartGeometry.edgeAt(chart = chart, x = 300f, y = 30f, reach = 6f)?.id

        assertEquals(
            expected = listOf("a", "ab", null),
            actual = listOf(box, arrow, nothing)
        )
    }

    private fun box(id: String, x: Int, y: Int) =
        ChartNode(id = id, text = id, x = x, y = y, width = 200, height = 70)
}
