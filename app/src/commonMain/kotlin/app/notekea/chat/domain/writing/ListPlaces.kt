package app.notekea.chat.domain.writing

import app.notekea.chat.domain.frame.FrameEntry
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.NoteDocument

/** The lists and tables of a note a line can be added to, each told by the heading over it. */
internal object ListPlaces {
    /** A list or table under [heading], with the [lines] right under it: a table's header, but never its rule. */
    class Place(val heading: FrameEntry, val lines: List<String>) {
        val title: String get() = titleOf(heading.line)
    }

    /**
     * Those of [text], in its order. None when one of them cannot be told by its heading: a list above the first one,
     * or a title the note writes twice, of which [UnderHeadings] only finds the first.
     */
    fun of(text: String): List<Place> {
        val body = NoteDocument.fromText(text).body.lines()
        val fenced = NoteEntries.fencedIn(body)
        val lines = NoteEntries.placedIn(body)
        val headings = lines.filterIndexed { at, one -> !fenced[at] && isHeading(one.line) }

        val places = NoteEntries.of(text).map { it.section }.distinct().map { section ->
            val heading = headings
                .firstOrNull { it.section == section }
                ?.takeIf { one -> headings.count { isSameTitle(it.line, one.line) } == 1 }
                ?: return emptyList()

            val under = lines.filter { it.section == section && it != heading && !NoteEntries.isBlankOrRule(it.line) }
            Place(heading, under.map { it.line })
        }

        return places
    }

    /** Whether [lines] hold what [added] joins: a row where it is one, an item otherwise. */
    fun isHeldBy(lines: List<String>, added: String): Boolean {
        val isRow = LineMarks.of(bodyOf(added).lines().first()).isTableRow
        return lines.map { LineMarks.of(it) }.any { if (isRow) it.isTableRow else it.isListItem }
    }

    /** The heading [added] opens with; null when it opens with none. */
    fun headingOf(added: String): String? = added
        .trim()
        .lines()
        .first()
        .takeIf { isHeading(it) }

    /**
     * Whether [added] joins a list or table the note has: items or rows, with no heading but the one it may open with.
     * A table with its own rule is a new one.
     */
    fun isJoining(added: String): Boolean {
        val lines = bodyOf(added).lines().filter { it.isNotBlank() }
        val first = LineMarks.of(lines.firstOrNull().orEmpty())
        val isItem = first.isListItem || first.isTableRow
        return isItem && lines.none { isHeading(it) || NoteEntries.isBlankOrRule(it) }
    }

    /** [added] to go under the [heading] of the note, in place of the one it opens with. */
    fun under(heading: FrameEntry, added: String): String = "${heading.line}\n${bodyOf(added)}"

    /** What [added] adds, without its marks nor the heading it opens with. */
    fun itemOf(added: String): String = bodyOf(added)
        .lines()
        .filter { it.isNotBlank() }
        .joinToString("; ") { LineEdit.textOf(it) }

    /** Whether two headings read alike, as [UnderHeadings] finds one: whatever the case. */
    fun isSameTitle(one: String, other: String): Boolean = titleOf(one).equals(titleOf(other), ignoreCase = true)

    private fun bodyOf(added: String): String = headingOf(added)
        ?.let { added.trim().substringAfter('\n', "").trim() }
        ?: added.trim()

    private fun titleOf(line: String): String = LineMarks.of(line).headingTitle

    private fun isHeading(line: String): Boolean = LineMarks.of(line).isSectionHeading
}
