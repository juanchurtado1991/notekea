package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR

/**
 * Keeps what is typed in a table cell inside it: a line break becomes a space and a pipe is escaped, and a space stays
 * before the cell's closing pipe.
 */
@OptIn(ExperimentalFoundationApi::class)
internal class CellInput(private val isInCell: () -> Boolean) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val changed = changedRange() ?: return

        if (!selection.collapsed || !isInCell()) return

        var cursor = selection.end

        for (index in changed.max - 1 downTo changed.min) {
            val typed = charAt(index)
            val isBarePipe = typed == PIPE && (index == 0 || charAt(index = index - 1) != ESCAPE)

            if (typed == NEW_LINE_CHAR) {
                replace(
                    index,
                    index + 1,
                    SPACE
                )
            } else if (isBarePipe) {
                replace(
                    index,
                    index,
                    ESCAPE.toString()
                )

                if (index < cursor) cursor++
            }
        }

        val isAtPipe = cursor < length && charAt(index = cursor) == PIPE

        if (isAtPipe) {
            replace(cursor, cursor, SPACE)
        }

        selection = TextRange(cursor)
    }

    companion object {
        private const val ESCAPE = '\\'
        private const val PIPE = '|'
        private const val SPACE = " "

        /** [text] as a cell holds it, for an edit not made by typing (a paste), by the same rules. */
        fun cellText(text: String): String = buildString {
            text.forEachIndexed { index, char ->
                val isBarePipe = char == PIPE && (index == 0 || text[index - 1] != ESCAPE)

                when {
                    char == NEW_LINE_CHAR -> append(SPACE)
                    isBarePipe -> append(ESCAPE).append(PIPE)
                    else -> append(char)
                }
            }
        }
    }
}
