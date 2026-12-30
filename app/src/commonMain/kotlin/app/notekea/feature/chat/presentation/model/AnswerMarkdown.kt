package app.notekea.feature.chat.presentation.model

import app.notekea.core.common.markdown.FenceTracker
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.designsystem.components.markdown.InlineLinks
import app.notekea.feature.chat.domain.answer.CitationMarks

object AnswerMarkdown {
    const val CITATION = "citation:"
    const val CARET = "caret"

    fun of(text: String, numbers: Set<Int>, isWriting: Boolean): String {
        val fences = FenceTracker()

        val lines = text.lines().map { line ->
            if (fences.read(line)) {
                line
            } else {
                named(line)
            }
        }

        val shown = cited(lines.joinToString("\n"), numbers)

        // Inside an open code block the caret would be read as code.
        if (!isWriting || fences.isOpen) return shown

        return shown.trimEnd() + InlineLinks.of(CARET, "\u200B")
    }

    private fun named(line: String): String = MarkdownPatterns.WIKI_LINK.replace(line) {
        "**${it.groups[3]?.value?.ifEmpty { null } ?: it.groupValues[2]}**"
    }

    private fun cited(text: String, numbers: Set<Int>): String {
        val drawn = StringBuilder()
        var copied = 0

        CitationMarks
            .of(text = text)
            .filter {
                it.number in numbers
            }.forEach { mark ->
                drawn.appendRange(text, copied, mark.range.first)
                val number = mark.number

                drawn.append(InlineLinks.of(CITATION + number, "\\[$number\\]"))

                copied = mark.range.last + 1
            }

        drawn.appendRange(text, copied, text.length)

        return drawn.toString()
    }
}
