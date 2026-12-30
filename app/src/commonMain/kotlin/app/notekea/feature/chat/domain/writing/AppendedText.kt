package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.LineEnds
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.markdown.TableRow

internal object AppendedText {
    fun of(before: String, added: String): String = UnderHeadings.placed(
        before,
        added,
        ::atEnd
    )

    private fun atEnd(before: String, added: String): String {
        // Line ends must match the note's: a lone LF in a CRLF note stops its tasks being ticked.
        val end = LineEnds.of(before)

        val text = LineEnds.withEnds(added.trim(), end)

        if (before.isBlank()) return text + end

        val kept = before.trimEnd()

        val last = kept.lines().last()

        val fence = openFenceOf(kept)

        val isListed = LineMarks.of(last).isListItem && LineMarks.of(text).isListItem

        // A row joins the table: after a blank line it would start a new one.
        val isRow = isRow(last) && isRow(text.lines().first())

        val gap = when {
            fence != null -> end + fence + end + end
            isListed || isRow -> end
            else -> end + end
        }

        return kept + gap + text + end
    }

    private fun isRow(line: String): Boolean {
        val quoted = line.substring(LineMarks.of(line).blockStart)
        return TableRow.cellsOf(line = quoted) != null
    }

    private fun openFenceOf(text: String): String? {
        val fences = FenceTracker()
        var opened: String? = null

        text.lines().forEach { line ->
            val wasOpen = fences.isOpen
            fences.read(line)

            if (!wasOpen && fences.isOpen) {
                opened = MarkdownSyntax
                    .FENCE_LINE
                    .find(line.substring(LineMarks.of(line).blockStart))
                    ?.groupValues
                    ?.get(index = 1)
            }
        }

        if (!fences.isOpen) return null

        return opened ?: MarkdownSyntax.FENCE
    }
}
