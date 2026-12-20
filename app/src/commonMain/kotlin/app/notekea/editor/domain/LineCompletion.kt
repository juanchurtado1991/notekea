package app.notekea.editor.domain

import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.YouTubeLinks

/** What Enter makes of a line that only starts an element: the code or the query of a fence, a table or a video. */
enum class LineCompletion {
    CODE, TABLE, VIDEO;

    companion object {
        private const val PIPE = '|'
        private val CELL_END = Regex(pattern = "(?<!\\\\)\\|")

        /** What the line of [text] that ends at the [cursor] becomes; null when Enter only breaks it. */
        fun of(text: CharSequence, cursor: Int): LineCompletion? {
            val start = text.lineStartAt(index = cursor)
            val isAtEnd = cursor > start && text.lineEndAt(index = cursor) == cursor
            if (!isAtEnd) return null
            val line = text.substring(startIndex = start, endIndex = cursor)

            val completion = when {
                MarkdownBlocks.isFenceChar(char = line.first()) -> {
                    CODE.takeIf { MarkdownSyntax.FENCE_LINE.containsMatchIn(input = line) }
                }

                line.first() == PIPE -> {
                    val isHeader = !isRowAt(text, index = start - 1) && !isRowAt(text, cursor + 1)

                    TABLE.takeIf {
                        isHeader && tableOf(header = line) != null
                    }
                }

                else -> {
                    VIDEO.takeIf {
                        YouTubeLinks.idOf(url = line.trim()) != null
                    }
                }
            }

            return completion?.takeUnless { isInCode(text = text, end = start) }
        }

        /** The table whose first row is [header], with an empty one; null when [header] is no row with a text. */
        fun tableOf(header: String): String? {
            val row = header.trimEnd()
            val columns = CELL_END.findAll(input = row).count() - 1
            val isRow = columns > 0 && row.any { it.isLetterOrDigit() }
            if (!isRow) return null

            val table = listOf(MarkdownSyntax.TABLE_DIVIDER_CELL, "")
                .fold(initial = row) { rows, cell ->
                    rows + "\n" + MarkdownSyntax.TABLE_COLUMN +
                        " $cell ${MarkdownSyntax.TABLE_COLUMN}".repeat(n = columns)
                }

            return table.takeIf {
                TableText.of(text = it) != null
            }
        }

        /** Whether the line that [index] is in is a table's row. */
        private fun isRowAt(text: CharSequence, index: Int): Boolean =
            index in text.indices && text[text.lineStartAt(index = index)] == PIPE

        private fun isInCode(text: CharSequence, end: Int): Boolean {
            val fences = FenceTracker()
            var lineStart = 0

            while (lineStart < end) {
                val lineEnd = text.lineEndAt(index = lineStart)
                fences.read(text = text, start = lineStart, end = lineEnd)
                lineStart = lineEnd + 1
            }

            return fences.isOpen
        }
    }
}
