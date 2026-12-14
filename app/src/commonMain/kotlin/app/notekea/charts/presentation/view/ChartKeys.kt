package app.notekea.charts.presentation.view

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import app.notekea.charts.domain.ChartEdit

/**
 * The chart editor's keys, while no words are being written: Delete or Backspace takes out what is chosen, Escape
 * lets it go; Ctrl (Cmd on macOS) with Z undoes, with Shift+Z or Y redoes, D duplicates, C copies, X cuts, V
 * pastes, A chooses all.
 */
internal class ChartKeys(
    private val editing: ChartEditing,
    private val actions: ChartEditorActions
) {
    fun pressed(event: KeyEvent): Boolean {
        if (editing.writing != null) return false
        val isCommand = event.isCtrlPressed || event.isMetaPressed

        return if (isCommand) {
            commanded(key = event.key, isShift = event.isShiftPressed)
        } else {
            plain(key = event.key)
        }
    }

    fun delete() {
        if (editing.chosen.isEmpty()) return
        actions.onEdit(ChartEdit.Remove(ids = editing.chosen))
        editing.release()
    }

    fun duplicate() {
        editing.copy()
        paste()
    }

    private fun cut() {
        editing.copy()
        delete()
    }

    private fun paste() {
        val (nodes, edges) = editing.copied ?: return
        actions.onEdit(ChartEdit.Paste(nodes = nodes, edges = edges, dx = OFFSET, dy = OFFSET))

        editing.copied = nodes.map {
            it.copy(
                x = it.x + OFFSET,
                y = it.y + OFFSET
            )
        } to edges

        editing.release()
    }

    private fun plain(key: Key): Boolean = when (key) {
        Key.Delete, Key.Backspace -> {
            delete()
            true
        }

        Key.Escape -> {
            editing.release()
            true
        }

        else -> {
            false
        }
    }

    private fun commanded(key: Key, isShift: Boolean): Boolean {
        when (key) {
            Key.Z -> if (isShift) actions.onRedo() else actions.onUndo()
            Key.Y -> actions.onRedo()
            Key.D -> duplicate()
            Key.C -> editing.copy()
            Key.X -> cut()
            Key.V -> paste()
            Key.A -> editing.chooseAll()
            else -> return false
        }

        return true
    }

    private companion object {
        const val OFFSET = 20
    }
}
