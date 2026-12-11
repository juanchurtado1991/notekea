package app.notekea.chat.domain.plan

/**
 * A line of a note as `change_line` rewrites it (4.2): the marks a line's text is written after (its indent, quote
 * marks, a heading's, a list item's or a task's) are kept when the new line leaves them out, as a model writes the
 * words it changes and not the "- " before them.
 */
object LineEdit {
    private val MARKS =
        Regex(pattern = "^\\s*(?:>\\s*)*(?:#{1,6}\\s+|(?:[-*+]|\\d+[.)])\\s+(?:\\[.]\\s+)?)?")
    private val INDENT = Regex(pattern = "^\\s*")
    private val BOX = Regex(pattern = "^\\s*(?:[-*+]\\s+|\\d+[.)]\\s+)?\\[([ xX])]")
    private val BARE_BOX = Regex(pattern = "^\\[[ xX]]\\s")
    private val MARKS_BOX = Regex(pattern = "\\[.]\\s+$")

    /** The marks [line] is written after, its indent first; empty when it has none. */
    fun marksOf(line: String): String = MARKS.find(input = line)?.value.orEmpty()

    /** The task box [line] is written after, ticked or not, lowercase: "x", " ", or empty when it has none. */
    fun boxOf(line: String): String = BOX
        .find(input = line)
        ?.groupValues
        ?.get(1)
        ?.lowercase()
        .orEmpty()

    /** [line]'s text without the marks it is written after. */
    fun textOf(line: String): String = line.removePrefix(prefix = marksOf(line = line)).trim()

    /** [new] as written in place of [old]: after [old]'s marks when it has none of its own, else at [old]'s indent. */
    fun written(old: String, new: String): String {
        val trimmed = new.trim()
        val isBare = marksOf(line = trimmed).isBlank()
        val indent = INDENT.find(input = old)?.value.orEmpty()
        return if (isBare) keptMarksOf(old = old, new = trimmed) + trimmed else indent + trimmed
    }

    // [old]'s marks, without its task box when [new] writes one: "[x] Restock gloves" ticks "- [ ] Restock gloves",
    // never "- [ ] [x] Restock gloves" (the code review of 2026-12-11).
    private fun keptMarksOf(old: String, new: String): String {
        val marks = marksOf(line = old)
        val isBoxed = BARE_BOX.containsMatchIn(input = new)
        return if (isBoxed) marks.replace(regex = MARKS_BOX, replacement = "") else marks
    }

    /**
     * [text] with the line [old], as a card showed it, means ([LineMatch], the frontmatter left out) written as [new];
     * null when no line, or several alike, read like [old]. Each other line, and its line endings, stay as they were.
     */
    fun changed(text: String, old: String, new: String): String? {
        val lines = text.split('\n')
        val start = bodyStartOf(lines = lines)

        val match = LineMatch.of(
            lines = lines
                .drop(n = start)
                .map { it.removeSuffix(suffix = "\r") },
            wanted = old,
            isShown = true
        ) as? LineMatch.One ?: return null

        val at = start + match.at
        val ending = if (lines[at].endsWith(suffix = "\r")) "\r" else ""

        val line = written(old = match.line, new = new) + ending

        return lines
            .toMutableList()
            .apply { set(index = at, element = line) }
            .joinToString(separator = "\n")
    }

    // The index of the first line after the frontmatter: 0 when the note has none, or it is never closed.
    private fun bodyStartOf(lines: List<String>): Int {
        val isOpened = lines.firstOrNull()?.trimEnd() == FENCE
        if (!isOpened) return 0

        val closing = lines
            .drop(n = 1)
            .indexOfFirst {
                it.trimEnd() == FENCE
            }

        return if (closing < 0) 0 else closing + 2
    }

    private const val FENCE = "---"
}
