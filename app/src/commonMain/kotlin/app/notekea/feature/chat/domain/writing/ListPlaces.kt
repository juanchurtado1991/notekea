package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.NoteEntries

internal object ListPlaces {
    class Place(val heading: FrameEntry, val lines: List<String>) {
        val title: String get() = titleOf(heading.line)
    }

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

    fun isHeldBy(lines: List<String>, added: String): Boolean {
        val isRow = LineMarks.of(bodyOf(added).lines().first()).isTableRow
        return lines.map { LineMarks.of(it) }.any { if (isRow) it.isTableRow else it.isListItem }
    }

    fun headingOf(added: String): String? = added
        .trim()
        .lines()
        .first()
        .takeIf { isHeading(it) }

    fun isJoining(added: String): Boolean {
        val lines = bodyOf(added).lines().filter { it.isNotBlank() }
        val first = LineMarks.of(lines.firstOrNull().orEmpty())
        val isItem = first.isListItem || first.isTableRow
        return isItem && lines.none { isHeading(it) || NoteEntries.isBlankOrRule(it) }
    }

    fun under(heading: FrameEntry, added: String): String = "${heading.line}\n${bodyOf(added)}"

    fun itemOf(added: String): String = bodyOf(added)
        .lines()
        .filter { it.isNotBlank() }
        .joinToString("; ") { LineEdit.textOf(it) }

    fun isSameTitle(one: String, other: String): Boolean = titleOf(one).equals(titleOf(other), ignoreCase = true)

    private fun bodyOf(added: String): String = headingOf(added)
        ?.let { added.trim().substringAfter('\n', "").trim() }
        ?: added.trim()

    private fun titleOf(line: String): String = LineMarks.of(line).headingTitle

    private fun isHeading(line: String): Boolean = LineMarks.of(line).isSectionHeading
}
