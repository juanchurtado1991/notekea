package app.notekea.core.notes.domain

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.TableRow

/** Whether [offset] of [text] is in a row of a table: rows under a header and its delimiter row, outside code. */
internal fun isInTable(text: String, offset: Int): Boolean {
    val at = text.substring(0, offset).count { it == NEW_LINE_CHAR }
    val fences = FenceTracker()

    // The rows until the one under [offset]'s, which may be its delimiter row; null for any other line.
    val rows = text
        .lineSequence()
        .take(at + 2)
        .map { line ->
            val isCode = fences.read(line)
            line.trim().takeIf { !isCode && TableRow.opensRow(it) }
        }.toList()

    val above = (at downTo 0).takeWhile { rows[it] != null }
    return above.any { TableRow.isDelimiterRow(rows.getOrNull(it + 1).orEmpty(), false) }
}
