package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.LineMatch
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.frame.NoteEntries
import app.notekea.core.domain.markdown.LineMarks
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

    /** [line]'s text without the marks it is written after. */
    fun textOf(line: String): String = line.removePrefix(marksOf(line)).trim()

    /** Whether [written] says what [old] does: the same text, and its task box, if any, ticked alike. */
    fun isAsWritten(written: String, old: String): Boolean {
        val isSameText = TaskMatch.plain(textOf(written)) == TaskMatch.plain(textOf(old))
        return isSameText && boxOf(written) == boxOf(old)
    }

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
     * [text] with the line [old] means ([LineMatch], frontmatter left out) written as [new]; null when no line, or
     * several, read like [old]. Of the same line written in several parts of the note, the one under [section]. Other
     * lines and their endings stay as they were.
     */
    fun changed(text: String, old: String, new: String, section: String? = null): String? {
        val lines = text.split('\n')
        val (at, line) = lineOf(lines, old, section) ?: return null
        val ending = if (lines[at].endsWith("\r")) "\r" else ""

        return lines
            .toMutableList()
            .apply {
                set(
                    at,
                    written(old = line, new = new) + ending
                )
            }.joinToString("\n")
    }

    /**
     * [text] without the line [old], as written or else with other marks ("- Milk" for "Milk"), its task box the same;
     * null when it is missing or there more than once, unless [section] says under which headings. A line that only
     * holds it ("Milk chocolate") is never taken out.
     */
    fun removed(text: String, old: String, section: String? = null): String? {
        val lines = text.split('\n')
        val start = bodyStartOf(lines)

        val body = lines.indices.drop(start)

        val told = toldApart(lines.drop(start), old, section)

        val written = body
            .filter { lines[it].trim() == old.trim() }
            .ifEmpty { body.filter { isSameText(lines[it], old) } }

        val at = (if (told == null) written.singleOrNull() else told.firstOrNull()?.plus(start)) ?: return null

        return lines
            .filterIndexed { index, _ -> index != at }
            .joinToString("\n")
    }

    private fun isSameText(line: String, other: String): Boolean =
        textOf(line).isNotEmpty() && textOf(line) == textOf(other) && boxOf(line) == boxOf(other)

    // Where [body] writes [old] under [section], when it writes it in several places; null when it does not.
    private fun toldApart(body: List<String>, old: String, section: String?): List<Int>? {
        val same = body.indices.filter { body[it].trim() == old.trim() }
        if (section == null || same.size < 2) return null
        val sections = NoteEntries.sectionsOf(body)
        return same.filter { sections[it] == section }
    }

    // Where the one line of [lines] that reads like [old] is, the frontmatter left out, and the line itself.
    private fun lineOf(lines: List<String>, old: String, section: String?): Pair<Int, String>? {
        val start = bodyStartOf(lines)
        val body = lines.drop(start).map { it.removeSuffix("\r") }

        val told = toldApart(body, old, section)
        if (told != null) return told.firstOrNull()?.let { start + it to body[it] }

        val match = LineMatch.of(
            lines = body,
            wanted = old,
            isShown = true
        ) as? LineMatch.One

        return match?.let {
            start + it.at to it.line
        }
    }

    // The index of the first line after the frontmatter: 0 when the note has none, or it is never closed.
    private fun bodyStartOf(lines: List<String>): Int = FrontmatterBlocks.closingLineOf(lines)?.plus(other = 1) ?: 0

    // A sentence's end before a piece of a line, and after it, the stop the piece's own or the rest's.
    private val ENDED = Regex("[.;!?]\\s+$")
    private val BEGUN = Regex("^(.?[.;!?]|[.;!?])(\\s|$)")
}
