package app.notekea.suggestions.domain

import app.notekea.core.domain.StringPatterns

/** Where a place of a note's text is, as people count: its line, from 1; and where a line is. */
internal object TextLines {
    fun lineOf(text: String, index: Int): Int =
        1 + text.take(n = index.coerceIn(range = 0..text.length)).count {
            it == StringPatterns.NEW_LINE_CHAR
        }

    /** The place of the [line] (from 1) of [text], without its line break. */
    fun placeOf(text: String, line: Int): IntRange {
        val lines = text.split(StringPatterns.NEW_LINE)

        val start = lines.take(n = line - 1).sumOf {
            it.length + 1
        }

        val length = lines.getOrNull(index = line - 1)?.length ?: 0
        return start until start + length
    }
}
