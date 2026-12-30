package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.LineMarks
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.TaskMatch
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.NoteEntries

internal object LinePlace {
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

    fun <T> copied(items: List<T>, copy: String, entryOf: (T) -> FrameEntry): List<T> = READINGS
        .map { read ->
            val said = read(copy)
            items.filter { said.isNotEmpty() && (read(entryOf(it).line) == said || read(entryOf(it).label) == said) }
        }.firstOrNull { it.isNotEmpty() }
        .orEmpty()

    fun now(body: List<String>, entry: FrameEntry): FrameEntry? {
        val at = under(body, entry.line, entry.section).firstOrNull { it.value.trim() == entry.line }?.index
        return at?.let { entry.copy(section = NoteEntries.sectionsOf(body)[it]) }
    }

    fun after(entry: FrameEntry, kind: ActionKind, line: String?, text: String?, section: String?): FrameEntry? {
        val isChange = kind == ActionKind.CHANGE_LINE
        val new = LineEdit.written(line.orEmpty(), text.orEmpty()).trim()

        val old = LineMarks.of(line.orEmpty().trim())
        val isUnder =
            isChange && old.isSectionHeading && (section == null || entry.section.startsWith(section))
        val headings = NoteEntries.renamed(entry.section, old.headingTitle, LineMarks.of(new).headingTitle)
        val now = if (isUnder) entry.copy(section = headings) else entry

        val isHere = section == null || section == entry.section
        val isTask = kind == ActionKind.COMPLETE_TASK
        val isIt = if (isTask) isTaskOf(entry, text) else line?.trim() == entry.line

        return when {
            !isHere || !isIt -> now
            isTask -> now.copy(LineEdit.ticked(entry.line))
            isChange -> now.copy(new)
            kind == ActionKind.REMOVE_LINE -> null
            else -> now
        }
    }

    private fun isTaskOf(entry: FrameEntry, text: String?): Boolean =
        TaskMatch.isWritten(text.orEmpty(), LineEdit.textOf(entry.line))

    fun timesIn(lines: List<String>, line: String): Int = lines.count { isSame(it, line) }

    fun isSame(one: String, other: String): Boolean = wordsOf(one) == wordsOf(other)

    private fun wordsOf(line: String): String = TaskMatch.plain(LineEdit.textOf(line))

    private val READINGS = listOf<(String) -> String>({ it.trim() }, LineEdit::textOf, ::wordsOf)
}
