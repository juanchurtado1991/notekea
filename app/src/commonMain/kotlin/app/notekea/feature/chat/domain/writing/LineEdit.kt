package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.feature.chat.domain.actions.TaskMatch
import app.notekea.feature.chat.domain.frame.NoteEntries

object LineEdit {
    fun marksOf(line: String): String = line.substring(0, LineMarks.of(line).textStart)

    /** Lowercase "x", a space, or empty when the line has no task box. */
    fun boxOf(line: String): String {
        val marks = LineMarks.of(line)
        return if (marks.isCheckbox) marks.taskState.toString().lowercase() else ""
    }

    fun isOpen(line: String): Boolean = boxOf(line) == OPEN_BOX

    fun textOf(line: String): String = line.removePrefix(marksOf(line)).trim()

    fun isAsWritten(written: String, old: String): Boolean =
        TaskMatch.isWritten(textOf(written), textOf(old)) && boxOf(written) == boxOf(old)

    fun written(old: String, new: String): String {
        val trimmed = new.trim()
        val isBare = marksOf(trimmed).isBlank()
        val indent = LineMarks.of(old).indent
        return if (isBare) keptMarksOf(old = old, new = trimmed) + trimmed else indent + trimmed
    }

    // The old box is dropped when the new text writes its own, or both would be written.
    private fun keptMarksOf(old: String, new: String): String {
        val marks = LineMarks.of(old)
        val beforeBox = old.substring(0, marks.boxStart)
        val isBoxWritten = marks.isTask && LineMarks.of(beforeBox + new).isTask
        return if (isBoxWritten) beforeBox else marksOf(old)
    }

    fun inPlaceOf(part: String, old: String, new: String): String? {
        val piece = textOf(part)
        val line = textOf(old)
        val at = line.indexOf(piece)
        if (piece.isEmpty() || at < 0) return new

        val before = line.substring(0, at)
        val after = line.substring(at + piece.length)

        val left = listOf(before, after)
            .filter { rest ->
                rest.any { it.isLetterOrDigit() }
            }.filter {
                it.trim() !in new
            }

        val isSentence = (before.isBlank() || ENDED.containsMatchIn(before)) &&
            (after.isBlank() || BEGUN.containsMatchIn(piece.takeLast(n = 1) + after))

        val isAllLeft = left.size == listOf(before, after).count { it.isNotBlank() }

        return when {
            left.isEmpty() -> new
            isSentence && isAllLeft -> marksOf(line = new) + before + textOf(new) + after
            else -> null
        }
    }

    fun changed(text: String, old: String, new: String, section: String? = null): String? = edited(
        text,
        { line -> written(line, new) }
    ) { body ->
        val there = LinePlace.under(body, old, section).filter { it.value.isNotBlank() }

        there
            .filter { it.value.trim() == old.trim() }
            .ifEmpty { TaskMatch.writtenAs(there.filter { isOfBox(it.value, old) }, textOf(old)) { textOf(it.value) } }
            .singleOrNull()
    }

    private fun isOfBox(line: String, old: String): Boolean = boxOf(old).let { it.isEmpty() || it == boxOf(line) }

    fun removed(text: String, old: String, section: String? = null): String? = edited(text, { null }) { body ->
        val there = LinePlace.under(body, old, section)

        there
            .filter { it.value.trim() == old.trim() }
            .ifEmpty { there.filter { isSameText(it.value, old) } }
            .singleOrNull()
    }

    /** With no section, only a task that is the only one of the note is ticked. */
    fun done(text: String, task: String, section: String? = null): String? = edited(text, ::ticked) { body ->
        val open = openWrittenIn(body, task, section)
        val isOne = open.size == 1 || (section != null && open.distinctBy { textOf(it.value) }.size == 1)
        open.firstOrNull()?.takeIf { isOne }
    }

    fun openIn(body: List<String>, task: String, section: String?): List<IndexedValue<String>> =
        TaskMatch.openOf(tasksIn(body, task, section), task, { isOpen(it.value) }) { textOf(it.value) }

    fun openWrittenIn(body: List<String>, task: String, section: String?): List<IndexedValue<String>> =
        TaskMatch.writtenAs(tasksIn(body, task, section), task) { textOf(it.value) }.filter { isOpen(it.value) }

    private fun tasksIn(body: List<String>, task: String, section: String?): List<IndexedValue<String>> {
        val fenced = NoteEntries.fencedIn(body)
        return LinePlace.under(body, task, section).filter { boxOf(it.value).isNotEmpty() && !fenced[it.index] }
    }

    fun ticked(line: String): String {
        if (!isOpen(line)) return line
        val state = LineMarks.of(line).boxStart + 1
        return line.replaceRange(state, state + 1, MarkdownSyntax.TASK_DONE_STATES.first().toString())
    }

    fun isSameText(line: String, other: String): Boolean =
        textOf(line).isNotEmpty() && textOf(line) == textOf(other) && boxOf(line) == boxOf(other)

    private fun edited(
        text: String,
        edit: (String) -> String?,
        find: (List<String>) -> IndexedValue<String>?
    ): String? {
        val lines = text.split('\n')
        val start = bodyStartOf(lines)
        val (at, found) = find(lines.drop(start).map { it.removeSuffix("\r") }) ?: return null
        val ending = lines[start + at].removePrefix(found)
        val left = edit(found)?.let { listOf(it + ending) }.orEmpty()
        return (lines.take(start + at) + left + lines.drop(start + at + 1)).joinToString("\n")
    }

    private fun bodyStartOf(lines: List<String>): Int = FrontmatterBlocks.closingLineOf(lines)?.plus(other = 1) ?: 0

    private const val OPEN_BOX = " "

    private val ENDED = Regex("[.;!?]\\s+$")
    private val BEGUN = Regex("^(.?[.;!?]|[.;!?])(\\s|$)")
}
