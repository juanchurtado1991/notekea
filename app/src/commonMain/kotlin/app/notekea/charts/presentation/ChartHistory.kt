package app.notekea.charts.presentation

import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit

/**
 * What Undo and Redo go back and forth through in one chart's editor: each change is a step, and the moves or the
 * resizing of one drag are a single step, ended when the drag ends ([end]). It keeps the last [MOST] steps.
 */
class ChartHistory {
    private val past = ArrayDeque<Chart>()
    private val future = ArrayDeque<Chart>()
    private var dragging: String? = null

    /** [edit] made to the chart as it was [before]. */
    fun record(before: Chart, edit: ChartEdit) {
        val drag = dragOf(edit = edit)
        val isNewStep = drag == null || drag != dragging

        if (isNewStep) {
            past.addLast(element = before)
            if (past.size > MOST) past.removeFirst()
        }

        future.clear()
        dragging = drag
    }

    /** A drag ended: the next move is a step of its own. */
    fun end() {
        dragging = null
    }

    /** The chart before the last step, if one; [current] is then what Redo gives back. */
    fun undo(current: Chart): Chart? = past.removeLastOrNull()?.also {
        future.addLast(element = current)
        dragging = null
    }

    fun redo(current: Chart): Chart? = future.removeLastOrNull()?.also {
        past.addLast(element = current)
        dragging = null
    }

    private fun dragOf(edit: ChartEdit): String? = when (edit) {
        is ChartEdit.Move, is ChartEdit.MoveAll -> MOVE
        is ChartEdit.Resize -> RESIZE
        else -> null
    }

    private companion object {
        const val MOST = 100
        const val MOVE = "move"
        const val RESIZE = "resize"
    }
}
