package app.notekea.feature.editor.presentation.view

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import app.notekea.feature.editor.domain.editing.TableAction
import app.notekea.feature.editor.domain.editing.TableCell
import app.notekea.feature.editor.domain.editing.TableText
import app.notekea.feature.editor.presentation.model.EditorIntent

internal class CellKeys(private val page: EditorPageState, private val onIntent: (EditorIntent) -> Unit) {
    fun onKey(event: KeyEvent): Boolean {
        val inCell = page.mode as? FieldMode.InCell

        val isIgnored = event.type != KeyEventType.KeyDown || event.hasCommandKey

        if (inCell == null || isIgnored) return false
        val table = inCell.table
        val cell = inCell.cell

        val selection = page.buffer.selection
        val isPlain = !event.isShiftPressed
        val isAtCellStart = selection.collapsed && selection.start == cell.start
        val isAtCellEnd = selection.collapsed && selection.start == cell.end
        val isAtStart = isPlain && isAtCellStart
        val isAtEnd = isPlain && isAtCellEnd

        val above = table.cell(cell.row - 1, cell.column)

        val below = table.cell(cell.row + 1, cell.column)

        val previous = table.cell(cell.row, cell.column - 1) ?: table.rows.getOrNull(cell.row - 1)?.last()

        val next = table.cell(cell.row, cell.column + 1) ?: table.rows.getOrNull(cell.row + 1)?.first()

        return when (event.key) {
            Key.Tab -> {
                if (isPlain) {
                    go(next) || edit(TableAction.NEXT_ROW)
                } else {
                    go(previous ?: cell)
                }
            }

            Key.Enter, Key.NumPadEnter -> {
                go(below) || edit(TableAction.ROW_BELOW)
            }

            Key.DirectionUp -> {
                isPlain && (go(above) || leaveUp(table))
            }

            Key.DirectionDown -> {
                isPlain && (go(below) || leaveDown(table))
            }

            Key.DirectionLeft -> {
                isAtStart && (go(previous) || leaveUp(table))
            }

            Key.DirectionRight -> {
                isAtEnd && (go(next?.start) || leaveDown(table))
            }

            // At the cell's edges they would delete its pipe.
            Key.Backspace -> {
                isAtCellStart
            }

            Key.Delete -> {
                isAtCellEnd
            }

            else -> {
                false
            }
        }
    }

    private fun go(to: TableCell?): Boolean = go(to?.end)

    private fun go(offset: Int?): Boolean {
        if (offset == null) return false
        page.buffer.edit { selection = TextRange(offset) }
        return true
    }

    private fun edit(action: TableAction): Boolean {
        onIntent(EditorIntent.OnTableEdit(action))
        return true
    }

    private fun leaveUp(table: TableText): Boolean {
        go((table.start - 1).takeIf { it >= 0 })

        return true
    }

    private fun leaveDown(table: TableText): Boolean {
        val nextBlock = (page.items.shown.max + 1).takeIf { it <= page.buffer.text.length }
        return go(table.afterStart ?: nextBlock) || edit(TableAction.AFTER)
    }
}
