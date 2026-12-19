package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.delete
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.substring
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.editor.domain.CardKind
import app.notekea.editor.domain.NoteCard

/**
 * Keeps a selected [card] whole: nothing is typed into it, and what deletes from it (cutting it) takes all of it. Only
 * `***` and `___` are typed after, as they also open a bold italic text.
 */
internal class CardInput(private val card: () -> NoteCard?) : InputTransformation {
    @OptIn(ExperimentalFoundationApi::class)
    override fun TextFieldBuffer.transformInput() {
        val card = card() ?: return
        if (changes.changeCount == 0) return

        val typed = (0 until changes.changeCount).joinToString(separator = "") {
            asCharSequence().substring(range = changes.getRange(changeIndex = it))
        }

        val opensText =
            card.kind == CardKind.DIVIDER &&
                originalText[card.start] != DASH &&
                NEW_LINE !in typed

        revertAllChanges()

        if (typed.isEmpty()) {
            delete(start = card.start, end = card.end)
            selection = TextRange(index = card.start)
        } else if (opensText) {
            replace(start = card.end, end = card.end, text = typed)
            selection = TextRange(index = card.end + typed.length)
        }
    }

    private companion object {
        const val DASH = '-'
    }
}
