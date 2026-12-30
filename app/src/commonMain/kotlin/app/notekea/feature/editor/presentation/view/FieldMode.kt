package app.notekea.feature.editor.presentation.view

import androidx.compose.ui.text.TextRange
import app.notekea.feature.editor.domain.blocks.NoteCard
import app.notekea.feature.editor.domain.editing.TableCell
import app.notekea.feature.editor.domain.editing.TableText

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
