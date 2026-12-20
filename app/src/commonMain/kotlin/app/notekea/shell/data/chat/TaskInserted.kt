package app.notekea.shell.data.chat

import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * A note's text with a task added after its last open task (else its last task) and the lines of that item, in its
 * quote or callout; every other line as it was. At the note's end ([AppendedText]) when it has no task.
 */
internal object TaskInserted {
    // What is before a line's text: its indent and the quote marks of a quote or callout.
    private val LEAD = MarkdownSyntax.QUOTE_PREFIX

    fun of(before: String, added: String): String {
        val tasks = TaskFinder().tasks(text = before)
        val anchor = tasks.lastOrNull { !it.isDone } ?: tasks.lastOrNull()

        if (anchor == null) return AppendedText.of(before = before, added = added)

        val start = before.lineStartAt(index = anchor.stateIndex)
        val lead = LEAD.find(input = before.substring(startIndex = start))?.value.orEmpty()

        val at = itemEndOf(
            text = before,
            from = before.lineEndAt(index = anchor.stateIndex),
            lead = lead
        )

        // Before the item's last line break, in that line's own ending: no other line of the note changes.
        val isCrlf = at > 0 && before[at - 1] == '\r'
        val cut = if (isCrlf) at - 1 else at
        val end = if (isCrlf) "\r\n" else "\n"

        return before.substring(startIndex = 0, endIndex = cut) + end + lead + added.trim() +
            before.substring(startIndex = cut)
    }

    // Where the item whose line ends at [from] ends: past the lines under it, indented deeper than [lead] or carrying
    // on its text, in the same quote; never past a blank line, a heading or another item of its list.
    private fun itemEndOf(text: String, from: Int, lead: String): Int {
        var end = from

        while (end < text.length) {
            val next = text.lineEndAt(index = end + 1)

            val line = text.substring(
                startIndex = end + 1,
                endIndex = next
            ).removeSuffix(suffix = "\r")

            val own = LEAD.find(input = line)?.value.orEmpty()
            val rest = line.substring(startIndex = own.length)
            val depth = LineMarks.of(line = own).quoteDepth
            val isSameQuote = depth == LineMarks.of(line = lead).quoteDepth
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
