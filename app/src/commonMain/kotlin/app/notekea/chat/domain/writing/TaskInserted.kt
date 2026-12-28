package app.notekea.chat.domain.writing

import app.notekea.core.domain.LineEnds
import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * A note's text with a task added after its last open task (else its last task) and that item's lines, in its quote or
 * callout. At the note's end ([AppendedText]) when it has no task.
 */
internal object TaskInserted {
    // What is before a line's text: its indent and the quote marks of a quote or callout.
    private val LEAD = MarkdownSyntax.QUOTE_PREFIX

    fun of(before: String, added: String): String {
        val tasks = TaskFinder().tasks(before)
        val anchor = tasks.lastOrNull { !it.isDone } ?: tasks.lastOrNull()

        if (anchor == null) return AppendedText.of(before, added)

        val start = before.lineStartAt(anchor.stateIndex)
        val lead = LEAD.find(before.substring(start))?.value.orEmpty()

        val at = itemEndOf(
            before,
            before.lineEndAt(anchor.stateIndex),
            lead
        )

        // Before the item's last line break, in that line's own ending, or the note's where the note ends with it: no
        // other line of the note changes.
        val isCrlf = at > 0 && before[at - 1] == '\r'
        val cut = if (isCrlf) at - 1 else at

        val end = when {
            at == before.length -> LineEnds.of(before)
            isCrlf -> StringPatterns.WINDOWS_NEW_LINE
            else -> StringPatterns.NEW_LINE
        }

        return before.substring(startIndex = 0, endIndex = cut) + end + lead + added.trim() +
            before.substring(cut)
    }

    // Where the item whose line ends at [from] ends: past the lines under it, indented deeper than [lead] or carrying
    // on its text, in the same quote; never past a blank line, a heading or another item of its list.
    private fun itemEndOf(text: String, from: Int, lead: String): Int {
        var end = from

        while (end < text.length) {
            val next = text.lineEndAt(end + 1)

            val line = text
                .substring(
                    startIndex = end + 1,
                    endIndex = next
                ).removeSuffix("\r")

            val own = LEAD.find(line)?.value.orEmpty()
            val rest = line.substring(own.length)
            val depth = LineMarks.of(own).quoteDepth
            val isSameQuote = depth == LineMarks.of(lead).quoteDepth
            val isDeeper = own.length > lead.length

            val isUnder =
                isSameQuote &&
                    rest.isNotBlank() &&
                    (isDeeper || !LineMarks.of(line = rest).run { isListItem || isHeading })

            if (!isUnder) return end
            end = next
        }

        return end
    }
}
