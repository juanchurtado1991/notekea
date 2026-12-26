package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.core.domain.markdown.LineMarks

/** Where a line of a note is, as the note may write the same one in several parts: under the headings it is said by. */
internal object LinePlace {
    /**
     * The lines of [body], with their places, where [line] may be: all of them with no [section], else those under it
     * alone, empty being above the first heading. With that heading gone, all of them again if one alone reads so.
     */
    fun under(body: List<String>, line: String, section: String?): List<IndexedValue<String>> {
        val lines = body.withIndex().toList()
        if (section == null) return lines
        val sections = NoteEntries.sectionsOf(body)

        return when {
            section in sections -> lines.filter { sections[it.index] == section }
            timesIn(body, line) == 1 -> lines
            else -> emptyList()
        }
    }

    /** [entry] as a change of [kind] of a [line], or a task's [text], under [section] leaves it; null if taken out. */
    fun after(entry: FrameEntry, kind: ActionKind, line: String?, text: String?, section: String?): FrameEntry? {
        val isChange = kind == ActionKind.CHANGE_LINE
        val new = LineEdit.written(line.orEmpty(), text.orEmpty()).trim()

        // A heading it is under may be the line written otherwise: the entry goes on, under the new one.
        val title = LineMarks.of(line.orEmpty().trim()).takeIf { it.isSectionHeading }?.headingTitle
        val isUnder = isChange && title != null && (section == null || entry.section.startsWith(section))
        val newTitle = LineMarks.of(new).headingTitle
        val now = if (isUnder) entry.copy(section = NoteEntries.renamed(entry.section, title, newTitle)) else entry

        val isHere = section == null || section == entry.section
        val isTask = kind == ActionKind.COMPLETE_TASK
        val isIt = if (isTask) text?.trim() == LineEdit.textOf(entry.line) else line?.trim() == entry.line

        return when {
            !isHere || !isIt -> now
            isTask -> now.copy(LineEdit.ticked(entry.line))
            isChange -> now.copy(new)
            kind == ActionKind.REMOVE_LINE -> null
            else -> now
        }
    }

    /** How many of [lines] read as [line], whatever their marks and boxes. */
    fun timesIn(lines: List<String>, line: String): Int = lines.count { isSame(it, line) }

    /** Whether [one] and [other] say the same, whatever their marks and boxes. */
    fun isSame(one: String, other: String): Boolean = wordsOf(one) == wordsOf(other)

    private fun wordsOf(line: String): String = TaskMatch.plain(LineEdit.textOf(line))
}
