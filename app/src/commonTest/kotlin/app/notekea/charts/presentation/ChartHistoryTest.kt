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
        chart = ChartEdits.of(chart = chart, edit = edit)
        history.record(before = before, edit = edit)
    }

    @Test
    fun `the moves of one drag undo at once, and redo gives them back`() {
        make(edit = ChartEdit.Add(shape = ChartShape.BOX, x = 100, y = 35))
        make(edit = ChartEdit.Move(id = "c1", x = 10, y = 10))
        make(edit = ChartEdit.Move(id = "c1", x = 50, y = 50))
        history.end()
        val moved = chart
        val undone = history.undo(current = chart)
        val redone = undone?.let { history.redo(current = it) }
        val places = listOf(undone, redone).map { "${it?.nodes?.single()?.x}" }

        assertEquals(
            expected = listOf("0", "${moved.nodes.single().x}"),
            actual = places
        )
    }

    // The charts review: a drag of several boxes sends their moves as one change a frame.
    @Test
    fun `boxes moved together move each, and undo at once`() {
        make(edit = ChartEdit.Add(shape = ChartShape.BOX, x = 100, y = 35))
        make(edit = ChartEdit.Add(shape = ChartShape.BOX, x = 400, y = 35))

        val moves = chart.nodes.map {
            ChartEdit.Move(
                id = it.id,
                x = it.x + 20,
                y = it.y
            )
        }

        make(edit = ChartEdit.MoveAll(moves = moves))
        make(edit = ChartEdit.MoveAll(moves = moves.map { it.copy(x = it.x + 20) }))
        history.end()
        val moved = chart.nodes.map { it.x }

        val undone = history
            .undo(current = chart)
            ?.nodes
            ?.map { it.x }

        assertEquals(
            expected = listOf(listOf(40, 340), listOf(0, 300)),
            actual = listOf(moved, undone)
        )
    }

    @Test
    fun `a change after an undo leaves nothing to redo`() {
        make(edit = ChartEdit.Add(shape = ChartShape.BOX, x = 100, y = 35))
        chart = history.undo(current = chart) ?: chart
        make(edit = ChartEdit.Add(shape = ChartShape.DIAMOND, x = 100, y = 35))
        val redone = history.redo(current = chart)
        assertEquals(expected = null, actual = redone)
    }
}
