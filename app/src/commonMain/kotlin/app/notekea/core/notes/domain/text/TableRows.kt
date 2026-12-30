package app.notekea.core.notes.domain.text

import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.TableRow

internal fun isInTable(text: String, offset: Int): Boolean {
    val at = text.substring(0, offset).count { it == NEW_LINE_CHAR }
    val fences = FenceTracker()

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
