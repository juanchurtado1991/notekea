package app.notekea.feature.chat.presentation.view

import app.notekea.core.common.markdown.InlineMarks
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.cards.CardLine

/** A draft as it reads. What a rewrite changes is as written: a link's target or a heading's level must be seen. */
internal object DraftLines {
    private const val SAME = 2
    private const val SAME_BUT_MARKS = 1
    private val EMPHASIS = InlineMarks.BOLD_MARK

    private class Line(val written: String) {
        val shown = readable(written)

        fun likeness(other: Line): Int = when {
            written == other.written -> SAME
            shown == other.shown -> SAME_BUT_MARKS
            else -> 0
        }
    }

    fun of(text: String, before: String? = null): List<DraftLine> {
        val new = linesOf(text)
        if (before == null) return new.map { DraftLine(it.shown) }

        return changesOf(linesOf(before), new)
    }

    private fun changesOf(old: List<Line>, new: List<Line>): List<DraftLine> {
        val kept = keptFrom(old, new)
        var at = 0
        var to = 0

        return buildList {
            while (at < old.size && to < new.size) {
                val likeness = old[at].likeness(new[to])

                when {
                    likeness > 0 && kept[at][to] == likeness + kept[at + 1][to + 1] -> {
                        addAll(pairOf(old[at++], new[to++]))
                    }

                    kept[at][to] == kept[at + 1][to] -> {
                        add(removed(old[at++]))
                    }

                    else -> {
                        add(added(new[to++]))
                    }
                }
            }

            old.drop(at).mapTo(this) { removed(it) }
            new.drop(to).mapTo(this) { added(it) }
        }
    }

    private fun pairOf(old: Line, new: Line): List<DraftLine> =
        if (old.written == new.written) listOf(DraftLine(new.shown)) else listOf(removed(old), added(new))

    private fun removed(line: Line) = DraftLine(line.written, DraftLine.Change.REMOVED)

    private fun added(line: Line) = DraftLine(line.written, DraftLine.Change.ADDED)

    /** The most that can be kept, in its order, of what follows each line of both. */
    private fun keptFrom(old: List<Line>, new: List<Line>): List<IntArray> {
        val kept = List(old.size + 1) { IntArray(new.size + 1) }

        for (at in old.indices.reversed()) {
            for (to in new.indices.reversed()) {
                val likeness = old[at].likeness(new[to])
                val paired = if (likeness > 0) likeness + kept[at + 1][to + 1] else 0
                kept[at][to] = maxOf(paired, kept[at + 1][to], kept[at][to + 1])
            }
        }

        return kept
    }

    private fun linesOf(text: String): List<Line> = text
        .lines()
        .filter { it.isNotBlank() }
        .map { Line(it.trimEnd()) }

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
