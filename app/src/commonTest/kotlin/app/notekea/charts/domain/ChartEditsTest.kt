package app.notekea.charts.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** The editor's changes to a chart: new boxes, moves, words, arrows, and what goes with a box taken out. */
class ChartEditsTest {
    private val two = after(
        Chart.EMPTY,
        ChartEdit.Add(ChartShape.ROUNDED, 100, 35),
        ChartEdit.Add(ChartShape.DIAMOND, 100, 200)
    )

    @Test
    fun `a box added is centred where it was dropped, on the grid, with an id of its own`() {
        val boxes = two.nodes.map { "${it.id} ${it.x},${it.y} ${it.shape}" }
        val expected = listOf("c1 0,0 ROUNDED", "c2 0,170 DIAMOND")
        assertEquals(expected, boxes)
    }

    @Test
    fun `an arrow joins two boxes once, never a box to itself`() {
        val chart = after(
            two,
            ChartEdit.Join("c1", "c2"),
            ChartEdit.Join("c1", "c2"),
            ChartEdit.Join("c1", "c1"),
            ChartEdit.Join("c1", "gone")
        )

        val arrows = chart.edges.map { "${it.id} ${it.from}>${it.to}" }
        assertEquals(listOf("c3 c1>c2"), arrows)
    }

    @Test
    fun `a box taken out takes its arrows, and one written and moved keeps them`() {
        val chart = after(
            two,
            ChartEdit.Join("c1", "c2"),
            ChartEdit.Write("c1", "Inicio"),
            ChartEdit.Move("c1", 5, 6),
            ChartEdit.Remove(setOf("c2"))
        )

        val shown = chart.nodes.map { "${it.text} ${it.x},${it.y}" } + chart.edges.map { it.id }
        assertEquals(listOf("Inicio 10,10"), shown)
    }

    private fun after(chart: Chart, vararg edits: ChartEdit): Chart {
        var result = chart
        for (edit in edits) result = ChartEdits.of(result, edit)
        return result
    }

    @Test
    fun `a pasted box gets a new id beside the copied one, with the arrow between copies`() {
        val joined = after(two, ChartEdit.Join("c1", "c2"))
        val paste = ChartEdit.Paste(joined.nodes, joined.edges, 20, 20)
        val chart = after(joined, paste)
        val boxes = chart.nodes.map { "${it.id} ${it.x},${it.y}" }
        val arrows = chart.edges.map { "${it.from}>${it.to}" }
        val expected = listOf("c1 0,0", "c2 0,170", "c4 20,20", "c5 20,190", "c1>c2", "c4>c5")

        assertEquals(
            expected,
            boxes + arrows
        )
    }

    @Test
    fun `a box resized, painted and reshaped keeps to the grid and its least size`() {
        val chart = after(
            two,
            ChartEdit.Resize("c1", 13, 94),
            ChartEdit.Paint(setOf("c1"), "4"),
            ChartEdit.Reshape(setOf("c1"), ChartShape.DATABASE),
            ChartEdit.Move("c2", 33, 47)
        )

        val boxes = chart.nodes.map { "${it.width}x${it.height} ${it.color} ${it.shape} ${it.x},${it.y}" }

        val expected = listOf("40x90 4 DATABASE 0,0", "200x70 null DIAMOND 30,50")
        assertEquals(expected, boxes)
    }
}
