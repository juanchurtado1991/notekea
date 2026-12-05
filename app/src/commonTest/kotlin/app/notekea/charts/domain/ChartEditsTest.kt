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
    fun `a box added is centred where it was dropped, on the grid, with an id of its own`() {
        val boxes = two.nodes.map { "${it.id} ${it.x},${it.y} ${it.shape}" }
        val expected = listOf("c1 0,0 ROUNDED", "c2 0,170 DIAMOND")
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
        assertEquals(expected = listOf("Inicio 10,10"), actual = shown)
    }

    private fun after(chart: Chart, vararg edits: ChartEdit): Chart {
        var result = chart
        for (edit in edits) result = ChartEdits.of(chart = result, edit = edit)
        return result
    }

    @Test
    fun `a pasted box gets a new id beside the copied one, with the arrow between copies`() {
        val joined = after(two, ChartEdit.Join(from = "c1", to = "c2"))
        val paste = ChartEdit.Paste(nodes = joined.nodes, edges = joined.edges, dx = 20, dy = 20)
        val chart = after(joined, paste)
        val boxes = chart.nodes.map { "${it.id} ${it.x},${it.y}" }
        val arrows = chart.edges.map { "${it.from}>${it.to}" }
        val expected = listOf("c1 0,0", "c2 0,170", "c4 20,20", "c5 20,190", "c1>c2", "c4>c5")

        assertEquals(
            expected = expected,
            actual = boxes + arrows
        )
    }

    @Test
    fun `a box resized, painted and reshaped keeps to the grid and its least size`() {
        val chart = after(
            two,
            ChartEdit.Resize(id = "c1", width = 13, height = 94),
            ChartEdit.Paint(ids = setOf("c1"), color = "4"),
            ChartEdit.Reshape(ids = setOf("c1"), shape = ChartShape.DATABASE),
            ChartEdit.Move(id = "c2", x = 33, y = 47)
        )

        val boxes =
            chart.nodes.map { "${it.width}x${it.height} ${it.color} ${it.shape} ${it.x},${it.y}" }

        val expected = listOf("40x90 4 DATABASE 0,0", "200x70 null DIAMOND 30,50")
        assertEquals(expected = expected, actual = boxes)
    }
}
