package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR

/** The line breaks around a [NoteCard], which takes its line with it when it leaves a note. */
object CardLines {
    /** [range], a card of [text], with the line break after it, or the one before it at the text's end. */
    fun lineOf(text: CharSequence, range: IntRange): IntRange {
        val hasBreakAfter = text.getOrNull(index = range.last + 1) == NEW_LINE_CHAR
        val hasBreakBefore = range.first > 0 && text[range.first - 1] == NEW_LINE_CHAR

        return when {
            hasBreakAfter -> range.first..range.last + 1
            hasBreakBefore -> range.first - 1..range.last
            else -> range
        }
    }
}
