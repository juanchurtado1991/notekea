package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks

/**
 * A note line as `change_line` rewrites it: the marks its text follows (indent, quote, heading, list item or task) are
 * kept when the new line leaves them out.
 */
object LineEdit {
    /** The marks [line] is written after ([LineMarks]), its indent first; empty when it has none. */
    fun marksOf(line: String): String = line.substring(
        0,
        LineMarks.of(line).textStart
    )

    /** The task box [line] is written after, ticked or not, lowercase: "x", " ", or empty when it has none. */
    fun boxOf(line: String): String {
        val marks = LineMarks.of(line)
        return if (marks.isCheckbox) marks.taskState.toString().lowercase() else ""
    }

    /** Whether [line] is a task still to do. */
    fun isOpen(line: String): Boolean = boxOf(line) == OPEN_BOX

    /** [line]'s text without the marks it is written after. */
    fun textOf(line: String): String = line.removePrefix(marksOf(line)).trim()

    /** Whether [written] is the line [old] ([TaskMatch.isWritten]), its task box, if any, ticked alike. */
    fun isAsWritten(written: String, old: String): Boolean =
        TaskMatch.isWritten(textOf(written), textOf(old)) && boxOf(written) == boxOf(old)

    /** [new] as written in place of [old]: after [old]'s marks when it has none of its own, else at [old]'s indent. */
    fun written(old: String, new: String): String {
        val trimmed = new.trim()
        val isBare = marksOf(trimmed).isBlank()
        val indent = LineMarks.of(old).indent
        return if (isBare) keptMarksOf(old = old, new = trimmed) + trimmed else indent + trimmed
    }

    // [old]'s marks, its task box left out when [new] writes one of its own after them: "[x] Restock gloves" ticks
    // "- [ ] Restock gloves", never "- [ ] [x] Restock gloves" (the code review of 2026-12-11).
    private fun keptMarksOf(old: String, new: String): String {
        val marks = LineMarks.of(old)
        val beforeBox = old.substring(0, marks.boxStart)
        val isBoxWritten = marks.isTask && LineMarks.of(beforeBox + new).isTask
        return if (isBoxWritten) beforeBox else marksOf(old)
    }

    /**
     * [new] as the whole line must read when [part] is only a piece of [old]: a sentence is changed in place, keeping
     * the rest. Null when [new] leaves out a rest that is no sentence.
     */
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

            // With the new one's own marks, a box it ticks above all.
            isSentence && isAllLeft -> marksOf(line = new) + before + textOf(new) + after

            else -> null
        }
    }

    /**
     * [text] with the line [old] ([TaskMatch.writtenAs], frontmatter left out) written as [new]; null when it is
     * missing where it is looked for ([LinePlace]: under [section], when said), its box is another, or it is there more
     * than once. A line that only holds its words is another. Other lines and their endings stay as they were.
     */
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

    // Whether [line] has the box [old] writes, when it writes one.
    private fun isOfBox(line: String, old: String): Boolean = boxOf(old).let { it.isEmpty() || it == boxOf(line) }

    /**
     * [text] without the line [old], as written or else with other marks ("- Milk" for "Milk"), its task box the same;
     * null when it is missing where it is looked for, or there more than once. A line that only holds it ("Milk
     * chocolate") is never taken out.
     */
    fun removed(text: String, old: String, section: String? = null): String? = edited(text, { null }) { body ->
        val there = LinePlace.under(body, old, section)

        there
            .filter { it.value.trim() == old.trim() }
            .ifEmpty { there.filter { isSameText(it.value, old) } }
            .singleOrNull()
    }

    /**
     * [text] with the open task [task] ticked; null when it is not where it is looked for, never another that holds its
     * words. Of those that read the same the first, once [section] says where: with none, it was the only one of the
     * note.
     */
    fun done(text: String, task: String, section: String? = null): String? = edited(text, ::ticked) { body ->
        val open = openWrittenIn(body, task, section)
        val isOne = open.size == 1 || (section != null && open.distinctBy { textOf(it.value) }.size == 1)
        open.firstOrNull()?.takeIf { isOne }
    }

    /** The open tasks of [body] the words [task] mean ([TaskMatch.openOf]) where it may be ([LinePlace]). */
    fun openIn(body: List<String>, task: String, section: String?): List<IndexedValue<String>> =
        TaskMatch.openOf(tasksIn(body, task, section), task, true, { isOpen(it.value) }) { textOf(it.value) }

    /** The open tasks of [body] that are [task] itself, a line found already, where it may be ([LinePlace]). */
    fun openWrittenIn(body: List<String>, task: String, section: String?): List<IndexedValue<String>> =
        TaskMatch.writtenAs(tasksIn(body, task, section), task) { textOf(it.value) }.filter { isOpen(it.value) }

    private fun tasksIn(body: List<String>, task: String, section: String?): List<IndexedValue<String>> {
        val fenced = NoteEntries.fencedIn(body)
        return LinePlace.under(body, task, section).filter { boxOf(it.value).isNotEmpty() && !fenced[it.index] }
    }

    /** [line] with its open task box ticked. */
    fun ticked(line: String): String {
        if (!isOpen(line)) return line
        val state = LineMarks.of(line).boxStart + 1
        return line.replaceRange(state, state + 1, MarkdownSyntax.TASK_DONE_STATES.first().toString())
    }

    /** Whether [line] reads letter by letter as [other], its box too, whatever the other marks. */
    fun isSameText(line: String, other: String): Boolean =
        textOf(line).isNotEmpty() && textOf(line) == textOf(other) && boxOf(line) == boxOf(other)

    // [text] with the line of its body [find] finds as [edit] leaves it: taken out when null.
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

    // The index of the first line after the frontmatter: 0 when the note has none, or it is never closed.
    private fun bodyStartOf(lines: List<String>): Int = FrontmatterBlocks.closingLineOf(lines)?.plus(other = 1) ?: 0

    private const val OPEN_BOX = " "

    // A sentence's end before a piece of a line, and after it, the stop the piece's own or the rest's.
    private val ENDED = Regex("[.;!?]\\s+$")
    private val BEGUN = Regex("^(.?[.;!?]|[.;!?])(\\s|$)")
}
