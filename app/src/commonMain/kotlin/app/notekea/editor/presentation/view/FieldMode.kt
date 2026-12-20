package app.notekea.editor.presentation.view

import androidx.compose.ui.text.TextRange
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.domain.TableCell
import app.notekea.editor.domain.TableText

/**
 * What the editor's text field is over, which decides what it shows ([range] of the note) and whether the cursor's
 * block is drawn around it: never more than one of these at a time.
 */
internal sealed interface FieldMode {
    val range: TextRange

    /** The cursor's blocks, written as they are: several blocks, a block of text, or the whole note in Source. */
    data class Blocks(override val range: TextRange) : FieldMode

    /** The cell of the table the cursor's block is, the cursor in it; the rest of the table is drawn. */
    data class InCell(
        val table: TableText,
        val cell: TableCell
    ) : FieldMode {
        override val range: TextRange get() = TextRange(start = cell.start, end = cell.end)
    }

    /** What is typed under the cursor's block, from [start]: the block above is drawn as it reads. */
    data class Under(
        val start: Int,
        override val range: TextRange
    ) : FieldMode

    /** The card the selection holds whole: it is drawn, and the field only hears its keys. */
    data class OnCard(val card: NoteCard) : FieldMode {
        override val range: TextRange get() = TextRange(start = card.start, end = card.end)
    }
}
