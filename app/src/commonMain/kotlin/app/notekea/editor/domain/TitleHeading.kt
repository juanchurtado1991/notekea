package app.notekea.editor.domain

import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.LineMarks

/**
 * A note's first line when it repeats the note's name as its heading ("# Arepas" in `Arepas.md`): the title above
 * already says it, so the editor shows it only while the cursor is on it.
 */
object TitleHeading {
    /**
     * Where the text after the heading starts in [text], past the blank lines under it ([text]'s length when nothing
     * follows); null when [text] does not start with [title] as its heading.
     */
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

    /** Whether [block] is the heading alone, so hiding it hides nothing else. */
    fun isAlone(block: CharSequence, title: String): Boolean = endOf(text = block, title = title) == block.length
}
