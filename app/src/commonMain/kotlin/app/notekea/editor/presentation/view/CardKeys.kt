package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.delete
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.editor.domain.CardKind
import app.notekea.editor.domain.CardLines
import app.notekea.editor.domain.NoteCard

/**
 * The keys of a selected card, which is never edited as text: an arrow leaves it (with Shift it selects on), Enter
 * adds a line under it, and Backspace or Delete takes it out of the note with its line.
 */
internal class CardKeys(private val page: EditorPageState) {
    /** False while no card is selected, and for the keys that are not the card's. */
    fun onKey(event: KeyEvent): Boolean {
        val card = page.card ?: return false

        val isIgnored =
            event.type != KeyEventType.KeyDown ||
                event.isCtrlPressed ||
                event.isAltPressed ||
                event.isMetaPressed

        if (isIgnored) return false
        val isExtending = event.isShiftPressed

        when (event.key) {
            Key.DirectionLeft, Key.DirectionUp -> {
                go(
                    to = card.start - 1,
                    from = card.end.takeIf { isExtending }
                )
            }

            Key.DirectionRight, Key.DirectionDown -> {
                go(
                    to = card.end + 1,
                    from = card.start.takeIf { isExtending }
                )
            }

            Key.Enter, Key.NumPadEnter -> {
                addLine(card = card)
            }

            Key.Backspace, Key.Delete -> {
                // Study cards go one by one, from their menu: a key would take all of them.
                if (card.kind != CardKind.DECK) remove(card = card)
            }

            Key.Tab -> {}

            else -> {
                return false
            }
        }

        return true
    }

    private fun go(to: Int, from: Int?) {
        if (to !in 0..page.buffer.text.length) return

        page.buffer.edit {
            selection = TextRange(
                start = from ?: to,
                end = to
            )
        }
    }

    private fun addLine(card: NoteCard) = page.buffer.edit {
        replace(start = card.end, end = card.end, text = NEW_LINE)
        selection = TextRange(index = card.end + 1)
    }

    private fun remove(card: NoteCard) {
        val line = CardLines.lineOf(text = page.buffer.text, range = card.range)

        page.buffer.edit {
            delete(
                start = line.first,
                end = line.last + 1
            )

            selection = TextRange(index = line.first)
        }
    }
}
