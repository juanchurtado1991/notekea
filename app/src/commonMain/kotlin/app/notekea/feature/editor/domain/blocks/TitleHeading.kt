package app.notekea.feature.editor.domain.blocks

import app.notekea.core.common.lineEndAt
import app.notekea.core.common.lineStartAt
import app.notekea.core.common.markdown.LineMarks

object TitleHeading {
    fun endOf(text: CharSequence, title: String): Int? {
        val lineEnd = text.lineEndAt(0)
        val line = text.substring(0, lineEnd).trim()
        val marks = LineMarks.of(line)
        val isFirstLevel = marks.headingLevel == 1 && marks.blockStart == 0
        val isTitle = isFirstLevel && marks.headingTitle == title.trim()
        if (!isTitle) return null

        val next = (lineEnd until text.length).firstOrNull {
            !text[it].isWhitespace()
        }

        return next?.let { text.lineStartAt(it) } ?: text.length
    }

    fun isAlone(block: CharSequence, title: String): Boolean = endOf(text = block, title = title) == block.length
}
