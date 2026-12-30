package app.notekea.feature.editor.domain.editing

import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.MarkdownBlocks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.markdown.TableRow
import app.notekea.core.notes.domain.attachments.YouTubeLinks

enum class LineCompletion {
    CODE,
    TABLE,
    VIDEO;

    companion object {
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
