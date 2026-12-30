package app.notekea.feature.editor.domain.blocks

import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR

object CardLines {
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
