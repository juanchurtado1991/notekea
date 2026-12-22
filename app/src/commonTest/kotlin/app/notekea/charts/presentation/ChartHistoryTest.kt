package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartEdits
import app.notekea.charts.domain.ChartShape
import kotlin.test.Test
import kotlin.test.assertEquals

/** Undo and Redo of a chart's editor: a drag's moves are one step, and a new change clears what Redo had. */
class ChartHistoryTest {
    private val history = ChartHistory()
    private var chart = Chart.EMPTY

    private fun make(edit: ChartEdit) {
        val before = chart
        chart = ChartEdits.of(chart, edit)
        history.record(before, edit)
    }

    @Test
    fun `the moves of one drag undo at once, and redo gives them back`() {
        make(ChartEdit.Add(ChartShape.BOX, 100, 35))
        make(ChartEdit.Move("c1", 10, 10))
        make(ChartEdit.Move("c1", 50, 50))
        history.end()
        val moved = chart
        val undone = history.undo(chart)
        val redone = undone?.let { history.redo(it) }
        val places = listOf(undone, redone).map { "${it?.nodes?.single()?.x}" }

        assertEquals(
            listOf("0", "${moved.nodes.single().x}"),
            places
        )
    }

    // The charts review: a drag of several boxes sends their moves as one change a frame.
    @Test
    fun `boxes moved together move each, and undo at once`() {
        make(ChartEdit.Add(ChartShape.BOX, 100, 35))
        make(ChartEdit.Add(ChartShape.BOX, 400, 35))

        val moves = chart.nodes.map {
            ChartEdit.Move(
                it.id,
                it.x + 20,
                it.y
            )
        }

        make(ChartEdit.MoveAll(moves))
        make(ChartEdit.MoveAll(moves.map { it.copy(x = it.x + 20) }))
        history.end()
        val moved = chart.nodes.map { it.x }

        val undone = history
            .undo(chart)
            ?.nodes
            ?.map { it.x }

        assertEquals(
            listOf(listOf(40, 340), listOf(0, 300)),
            listOf(moved, undone)
        )
    }

    @Test
    fun `a change after an undo leaves nothing to redo`() {
        make(ChartEdit.Add(ChartShape.BOX, 100, 35))
        chart = history.undo(chart) ?: chart
        make(ChartEdit.Add(ChartShape.DIAMOND, 100, 35))
        val redone = history.redo(chart)
        assertEquals(null, redone)
    }
}
