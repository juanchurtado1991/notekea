package app.notekea.editor.presentation.view

import androidx.compose.ui.text.TextRange
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.domain.TableCell
import app.notekea.editor.domain.TableText

internal sealed interface FieldMode {
    val range: TextRange

    data class Blocks(override val range: TextRange) : FieldMode

    data class InCell(val table: TableText, val cell: TableCell) : FieldMode {
        override val range: TextRange get() = TextRange(cell.start, cell.end)
    }

    data class Under(val start: Int, override val range: TextRange) : FieldMode

    data class OnCard(val card: NoteCard) : FieldMode {
        override val range: TextRange get() = TextRange(card.start, card.end)
    }
}
