package app.notekea.charts.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The editor's changes to a chart: new boxes, moves, words, arrows, and what goes with a box taken out. */
class ChartEditsTest {
    private val two = after(
        Chart.EMPTY,
        ChartEdit.Add(shape = ChartShape.ROUNDED, x = 100, y = 35),
        ChartEdit.Add(shape = ChartShape.DIAMOND, x = 100, y = 200)
    )

    @Test
    fun `a box added is centred where it was dropped, with an id of its own`() {
        val boxes = two.nodes.map { "${it.id} ${it.x},${it.y} ${it.shape}" }
        val expected = listOf("c1 0,0 ROUNDED", "c2 0,165 DIAMOND")
        assertEquals(expected = expected, actual = boxes)
    }

    @Test
    fun `an arrow joins two boxes once, never a box to itself`() {
        val chart = after(
            two,
            ChartEdit.Join(from = "c1", to = "c2"),
            ChartEdit.Join(from = "c1", to = "c2"),
            ChartEdit.Join(from = "c1", to = "c1"),
            ChartEdit.Join(from = "c1", to = "gone")
        )

        val arrows = chart.edges.map { "${it.id} ${it.from}>${it.to}" }
        assertEquals(expected = listOf("c3 c1>c2"), actual = arrows)
    }

    @Test
    fun `a box taken out takes its arrows, and one written and moved keeps them`() {
        val chart = after(
            two,
            ChartEdit.Join(from = "c1", to = "c2"),
            ChartEdit.Write(id = "c1", text = "Inicio"),
            ChartEdit.Move(id = "c1", x = 5, y = 6),
            ChartEdit.Remove(ids = setOf("c2"))
        )

        val shown = chart.nodes.map { "${it.text} ${it.x},${it.y}" } + chart.edges.map { it.id }
        assertEquals(expected = listOf("Inicio 5,6"), actual = shown)
    }

    private fun after(chart: Chart, vararg edits: ChartEdit): Chart {
        var result = chart
        for (edit in edits) result = ChartEdits.of(chart = result, edit = edit)
        return result
    }
}
