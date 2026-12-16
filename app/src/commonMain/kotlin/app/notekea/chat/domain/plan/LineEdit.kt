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
        return if (isBare) marksOf(line = old) + trimmed else indent + trimmed
    }

    /**
     * [new] as the whole line must read when [part] is only a piece of [old]: the rest of [old] is kept, unless [new]
     * writes it already. "Harvest from late July." changed took "Water early in the morning." out with it (2026-12-16).
     */
    fun inPlaceOf(part: String, old: String, new: String): String {
        val piece = textOf(line = part)
        val line = textOf(line = old)
        val at = line.indexOf(string = piece)
        if (piece.isEmpty() || at < 0) return new

        val before = line.substring(startIndex = 0, endIndex = at)
        val after = line.substring(startIndex = at + piece.length)

        val isWritten = listOf(before, after).any { rest ->
            rest.any { it.isLetterOrDigit() } && rest.trim() in new
        }

        val isCut = listOfNotNull(before.lastOrNull(), after.firstOrNull()).any {
            it.isLetterOrDigit()
        }

        return if (isWritten || isCut) {
            new
        } else {
            // With the new one's own marks, a box it ticks above all.
            marksOf(line = new) + before + textOf(line = new) + after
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

    /** [text] without the line [old] means, found as [changed] finds it; null when none, or several alike, read so. */
    fun removed(text: String, old: String): String? {
        val lines = text.split('\n')
        val (at, _) = lineOf(lines = lines, old = old) ?: return null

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
