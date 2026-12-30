package app.notekea.feature.chat.presentation.view

import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.cards.CardLine

/** A draft as it reads. What a rewrite changes is as written: a link's target or a heading's level must be seen. */
internal object DraftLines {
    private val EMPHASIS = InlineMarks.BOLD_MARK

    fun of(text: String, before: String? = null): List<DraftLine> {
        val added = linesOf(text)
        if (before == null) return added.map { DraftLine(readable(it)) }

        val old = linesOf(before).toSet()
        val gone = (old - added.toSet()).groupByTo(mutableMapOf()) { readable(it) }

        return added.flatMap { line ->
            val shown = readable(line)
            val was = if (line in old) null else gone[shown]?.removeFirstOrNull()

            when {
                line in old -> listOf(DraftLine(shown))
                was == null -> listOf(DraftLine(line))
                else -> listOf(DraftLine(was, DraftLine.Change.REMOVED), DraftLine(line, DraftLine.Change.ADDED))
            }
        }
    }

    private fun linesOf(text: String): List<String> = text
        .lines()
        .filter { it.isNotBlank() }
        .map { it.trimEnd() }

    private fun readable(line: String): String {
        val marks = LineMarks.of(line)

        val words = if (marks.isHeading) {
            marks.headingTitle
        } else {
            line.substring(marks.blockStart)
        }

        return MarkdownPatterns
            .withLinksShown(text = words)
            .replace(EMPHASIS, "")
            .replace(CardLine.SOURCE, "")
            .trimEnd()
    }
}
