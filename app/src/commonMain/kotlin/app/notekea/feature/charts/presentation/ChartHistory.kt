package app.notekea.feature.charts.presentation

import app.notekea.feature.charts.domain.Chart
import app.notekea.feature.charts.domain.ChartEdit

class ChartHistory {
    private val past = ArrayDeque<Chart>()
    private val future = ArrayDeque<Chart>()
    private var dragging: String? = null

    fun record(before: Chart, edit: ChartEdit) {
        val drag = dragOf(edit)
        val isNewStep = drag == null || drag != dragging

        if (isNewStep) {
            past.addLast(before)
            if (past.size > MOST) past.removeFirst()
        }

        future.clear()
        dragging = drag
    }

    fun end() {
        dragging = null
    }

    fun undo(current: Chart): Chart? = past.removeLastOrNull()?.also {
        future.addLast(current)
        dragging = null
    }

    fun redo(current: Chart): Chart? = future.removeLastOrNull()?.also {
        past.addLast(current)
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
