package app.notekea.chat.presentation.model

import app.notekea.chat.domain.answer.CitationMarks
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.presentation.designsystem.components.markdown.InlineLinks

/**
 * An answer's text as the Markdown the chat draws, as the model writes Markdown: each `[n]` of a source it has becomes
 * that citation's inline content, a wiki link its name in bold, and while the model writes a caret stands where it
 * writes next.
 */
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

        val shown = cited(
            lines.joinToString("\n"),
            numbers
        )

        // Inside an open block of code a caret would be read as code.
        if (!isWriting || fences.isOpen) return shown

        return shown.trimEnd() + InlineLinks.of(CARET, "\u200B")
    }

    private fun named(line: String): String = MarkdownPatterns.WIKI_LINK.replace(line) {
        "**${it.groups[3]?.value?.ifEmpty { null } ?: it.groupValues[2]}**"
    }

    // What is a citation is the answer check's rule ([CitationMarks]): one drawn is one the check counted.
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

                drawn.append(
                    InlineLinks.of(
                        CITATION + number,
                        "\\[$number\\]"
                    )
                )

                copied = mark.range.last + 1
            }

        drawn.appendRange(text, copied, text.length)

        return drawn.toString()
    }
}
