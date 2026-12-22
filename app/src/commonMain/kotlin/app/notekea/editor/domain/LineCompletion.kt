package app.notekea.editor.domain

import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow
import app.notekea.core.notes.domain.YouTubeLinks

/** What Enter makes of a line that only starts an element: the code or the query of a fence, a table or a video. */
enum class LineCompletion {
    CODE,
    TABLE,
    VIDEO;

    companion object {
        /** What the line of [text] that ends at the [cursor] becomes; null when Enter only breaks it. */
        fun of(text: CharSequence, cursor: Int): LineCompletion? {
            val start = text.lineStartAt(cursor)
            val isAtEnd = cursor > start && text.lineEndAt(index = cursor) == cursor
            if (!isAtEnd) return null
            val line = text.substring(start, cursor)

            val completion = when {
                MarkdownBlocks.isFenceChar(line.first()) -> {
                    CODE.takeIf { MarkdownSyntax.FENCE_LINE.containsMatchIn(line) }
                }

                TableRow.opensRow(line) -> {
                    val isHeader = !isRowAt(text, start - 1) && !isRowAt(text, cursor + 1)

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

            return completion?.takeUnless { isInCode(text, start) }
        }

        /** The table whose first row is [header], with an empty one; null when [header] is no row with a text. */
        fun tableOf(header: String): String? {
            val row = header.trimEnd()
            val columns = TableRow.pipesOf(row = row).size - 1
            val isRow = columns > 0 && row.any { it.isLetterOrDigit() }
            if (!isRow) return null

            val table = listOf(MarkdownSyntax.TABLE_DIVIDER_CELL, "")
                .fold(row) { rows, cell ->
                    rows + "\n" + MarkdownSyntax.TABLE_COLUMN +
                        " $cell ${MarkdownSyntax.TABLE_COLUMN}".repeat(columns)
                }

            return table.takeIf {
                TableText.of(text = it) != null
            }
        }

        /** Whether the line that [index] is in is a table's row. */
        private fun isRowAt(text: CharSequence, index: Int): Boolean = index in text.indices &&
            TableRow.opensRow(text, text.lineStartAt(index))

        private fun isInCode(text: CharSequence, end: Int): Boolean {
            val fences = FenceTracker()
            var lineStart = 0

            while (lineStart < end) {
                val lineEnd = text.lineEndAt(lineStart)
                fences.read(text, lineStart, lineEnd)
                lineStart = lineEnd + 1
            }

            return fences.isOpen
        }
    }
}
