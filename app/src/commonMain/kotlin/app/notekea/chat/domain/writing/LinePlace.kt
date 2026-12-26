package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.core.domain.markdown.LineMarks

/**
 * Which line of a note is said, and where it is: a line is its text whole, its dates too, and the headings it is under,
 * as the note may write the same one in several parts.
 */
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

    /**
     * The [items] that [said] names, by what each [nameOf] writes: those written so, else those written so but for
     * their marks and box, else those that say the same but for their dates and Markdown. One that says it as written
     * is never taken for another that says it nearly.
     */
    fun <T> named(items: List<T>, said: String, nameOf: (T) -> String): List<T> = READINGS
        .map { read -> items.filter { read(said).isNotEmpty() && read(nameOf(it)) == read(said) } }
        .firstOrNull { it.isNotEmpty() }
        .orEmpty()

    /** The one of [items], lines offered to choose, that [said] is: with its headings, or alone when one reads so. */
    fun <T> chosen(items: List<T>, said: String, entryOf: (T) -> FrameEntry): T? =
        named(items, said) { entryOf(it).label }.singleOrNull()
            ?: named(items, said) { entryOf(it).line }.singleOrNull()

    /** [entry] where [body] writes it now; null when it is gone. */
    fun now(body: List<String>, entry: FrameEntry): FrameEntry? {
        val at = under(body, entry.line, entry.section).firstOrNull { it.value.trim() == entry.line }?.index
        return at?.let { entry.copy(section = NoteEntries.sectionsOf(body)[it]) }
    }

    /** [entry] as a change of [kind] of a [line], or a task's [text], under [section] leaves it; null if taken out. */
    fun after(entry: FrameEntry, kind: ActionKind, line: String?, text: String?, section: String?): FrameEntry? {
        val isChange = kind == ActionKind.CHANGE_LINE
        val new = LineEdit.written(line.orEmpty(), text.orEmpty()).trim()

        // A heading it is under may be the line written otherwise: the entry goes on, under the new one.
        val old = LineMarks.of(line.orEmpty().trim())
        val isUnder =
            isChange && old.isSectionHeading && (section == null || entry.section.startsWith(section))
        val headings = NoteEntries.renamed(entry.section, old.headingTitle, LineMarks.of(new).headingTitle)
        val now = if (isUnder) entry.copy(section = headings) else entry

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

    // How a line is read to be compared, the closest first.
    private val READINGS = listOf<(String) -> String>({ it.trim() }, LineEdit::textOf, ::wordsOf)
}
