package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.LineMatch
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks

/**
 * A line of a note as `change_line` rewrites it (4.2): the marks a line's text is written after (its indent, quote
 * marks, a heading's, a list item's or a task's) are kept when the new line leaves them out, as a model writes the
 * words it changes and not the "- " before them.
 */
object LineEdit {
    /** The marks [line] is written after ([LineMarks]), its indent first; empty when it has none. */
    fun marksOf(line: String): String = line.substring(
        startIndex = 0,
        endIndex = LineMarks.of(line = line).textStart
    )

    /** The task box [line] is written after, ticked or not, lowercase: "x", " ", or empty when it has none. */
    fun boxOf(line: String): String {
        val marks = LineMarks.of(line = line)
        return if (marks.isCheckbox) marks.taskState.toString().lowercase() else ""
    }

    /** [line]'s text without the marks it is written after. */
    fun textOf(line: String): String = line.removePrefix(prefix = marksOf(line = line)).trim()

    /** [new] as written in place of [old]: after [old]'s marks when it has none of its own, else at [old]'s indent. */
    fun written(old: String, new: String): String {
        val trimmed = new.trim()
        val isBare = marksOf(line = trimmed).isBlank()
        val indent = LineMarks.of(line = old).indent
        return if (isBare) keptMarksOf(old = old, new = trimmed) + trimmed else indent + trimmed
    }

    // [old]'s marks, its task box left out when [new] writes one of its own after them: "[x] Restock gloves" ticks
    // "- [ ] Restock gloves", never "- [ ] [x] Restock gloves" (the code review of 2026-12-11).
    private fun keptMarksOf(old: String, new: String): String {
        val marks = LineMarks.of(line = old)
        val beforeBox = old.substring(startIndex = 0, endIndex = marks.boxStart)
        val isBoxWritten = marks.isTask && LineMarks.of(line = beforeBox + new).isTask
        return if (isBoxWritten) beforeBox else marksOf(line = old)
    }

    /**
     * [new] as the whole line must read when [part] is only a piece of [old]: a sentence is changed in its place, as
     * "Harvest from late July." must not take "Water early in the morning." out with it. Null when [new] leaves out
     * a rest that is no sentence, so whether it goes cannot be told.
     */
    fun inPlaceOf(part: String, old: String, new: String): String? {
        val piece = textOf(line = part)
        val line = textOf(line = old)
        val at = line.indexOf(string = piece)
        if (piece.isEmpty() || at < 0) return new

        val before = line.substring(startIndex = 0, endIndex = at)
        val after = line.substring(startIndex = at + piece.length)

        val left = listOf(before, after)
            .filter { rest ->
                rest.any { it.isLetterOrDigit() }
            }
            .filter {
                it.trim() !in new
            }

        val isSentence = (before.isBlank() || ENDED.containsMatchIn(input = before)) &&
            (after.isBlank() || BEGUN.containsMatchIn(input = piece.takeLast(n = 1) + after))

        val isAllLeft = left.size == listOf(before, after).count { it.isNotBlank() }

        return when {
            left.isEmpty() -> new

            // With the new one's own marks, a box it ticks above all.
            isSentence && isAllLeft -> marksOf(line = new) + before + textOf(line = new) + after

            else -> null
        }
    }

    /**
     * [text] with the line [old], as a card showed it, means ([LineMatch], the frontmatter left out) written as [new];
     * null when no line, or several alike, read like [old]. Each other line, and its line endings, stay as they were.
     */
    fun changed(text: String, old: String, new: String): String? {
        val lines = text.split('\n')
        val (at, line) = lineOf(lines = lines, old = old) ?: return null
        val ending = if (lines[at].endsWith(suffix = "\r")) "\r" else ""

        return lines
            .toMutableList()
            .apply {
                set(
                    index = at,
                    element = written(old = line, new = new) + ending
                )
            }
            .joinToString(separator = "\n")
    }

    /**
     * [text] without the line [old], the one a card showed, word for word: null when it is not there, or is there more
     * than once. A line that only reads like it is another ("Milk chocolate" for "Milk"), never taken out for it.
     */
    fun removed(text: String, old: String): String? {
        val lines = text.split('\n')
        val start = bodyStartOf(lines = lines)

        val at = lines
            .indices
            .filter {
                it >= start && lines[it].trim() == old.trim()
            }
            .singleOrNull() ?: return null

        return lines
            .filterIndexed { index, _ -> index != at }
            .joinToString(separator = "\n")
    }

    // Where the one line of [lines] that reads like [old] is, the frontmatter left out, and the line itself.
    private fun lineOf(lines: List<String>, old: String): Pair<Int, String>? {
        val start = bodyStartOf(lines = lines)

        val match = LineMatch.of(
            lines = lines
                .drop(n = start)
                .map { it.removeSuffix(suffix = "\r") },
            wanted = old,
            isShown = true
        ) as? LineMatch.One

        return match?.let {
            start + it.at to it.line
        }
    }

    // The index of the first line after the frontmatter: 0 when the note has none, or it is never closed.
    private fun bodyStartOf(lines: List<String>): Int =
        FrontmatterBlocks.closingLineOf(lines = lines)?.plus(other = 1) ?: 0

    // A sentence's end before a piece of a line, and after it, the stop the piece's own or the rest's.
    private val ENDED = Regex(pattern = "[.;!?]\\s+$")
    private val BEGUN = Regex(pattern = "^(.?[.;!?]|[.;!?])(\\s|$)")
}
