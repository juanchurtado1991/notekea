package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.LineMarks

/**
 * A note's first line when it repeats the note's name as its heading ("# Arepas" in `Arepas.md`): the title above the
 * text says it already, so the editor shows it only while the cursor is on it.
 */
object TitleHeading {
    /**
     * Where the text after the heading starts in [text], past the blank lines under it ([text]'s length when nothing
     * follows); null when [text] does not start with [title] as its heading.
     */
    fun endOf(text: CharSequence, title: String): Int? {
        val lineEnd = text.indexOf(char = NEW_LINE_CHAR).takeIf { it >= 0 } ?: text.length
        val line = text.substring(startIndex = 0, endIndex = lineEnd).trim()
        val marks = LineMarks.of(line = line)
        val isFirstLevel = marks.headingLevel == 1 && marks.blockStart == 0
        val isTitle = isFirstLevel && marks.headingTitle == title.trim()
        if (!isTitle) return null

        val next = (lineEnd until text.length).firstOrNull {
            !text[it].isWhitespace()
        }

        val lineStart = next?.let {
            text.lastIndexOf(char = NEW_LINE_CHAR, startIndex = it) + 1
        }

        return lineStart ?: text.length
    }

    /** Whether [block], a block of the note, is the heading alone: hiding it hides nothing else. */
    fun isAlone(block: CharSequence, title: String): Boolean =
        endOf(text = block, title = title) == block.length
}
