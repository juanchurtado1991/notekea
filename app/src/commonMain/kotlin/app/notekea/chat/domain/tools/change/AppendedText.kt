package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.domain.markdown.MarkdownSyntax

/** What two texts appended to one note hold of each other, line by line, so that no line of either is lost. */
internal object AppendedText {
    private const val REPEATED_WORDS = 6
    private const val REPEATED_LETTERS = 4
    private const val REPEATED_PARTS = 5
    private const val REPEATED_SHARE = 4
    private const val ADDRESS = "://"
    private val WORD = Regex("[\\p{L}\\p{N}]+")

    /** The lines of [step]'s text, past their indent; one with no letter or digit (a rule, "- [ ]") says nothing. */
    fun linesOf(step: PlannedStep): Set<String> = textOf(step)
        .lines()
        .map { it.trim() }
        .filter { WORD.containsMatchIn(it) }
        .toSet()

    /** Whether [one] says all that [other] says: each line of it as written or, in prose, worded otherwise. */
    fun holds(one: PlannedStep, other: PlannedStep): Boolean {
        val lines = linesOf(one)
        val held = linesOf(other)
        val isProse = !hasItems(textOf(one)) && !hasItems(textOf(other))

        return held.isNotEmpty() &&
            held.all { it in lines || (isProse && isSaidIn(it, textOf(one))) }
    }

    /** Whether [step] is [earlier] written again from its start with some of its lines, or none, left out. */
    fun isShortened(step: PlannedStep, earlier: PlannedStep): Boolean {
        val lines = linesOf(step)
        val before = linesOf(earlier)

        return lines.isNotEmpty() &&
            lines.first() == before.firstOrNull() &&
            before.containsAll(lines)
    }

    // Prose that says [line] again: four fifths of its words are in [text], as the same tip worded twice, and each
    // name and figure of it: "call Ana about the budget" and "call Luis about the budget" are two lines.
    private fun isSaidIn(line: String, text: String): Boolean {
        val written = WORD.findAll(text.lowercase()).map { it.value }.toSet()
        val words = WORD.findAll(line).map { it.value }.toList()

        val telling = words
            .filter { word -> word.length >= REPEATED_LETTERS && word.all { it.isLetter() } }
            .map { it.lowercase() }
            .toSet()

        val named = words.drop(1).filter { it.first().isUpperCase() } + words.filter { it.first().isDigit() }

        return telling.size >= REPEATED_WORDS &&
            telling.count { it in written } * REPEATED_PARTS >= telling.size * REPEATED_SHARE &&
            named.all { it.lowercase() in written }
    }

    // A table's row, a task, a link or an address anywhere in the text: an item of its own. The model's writing is
    // read as VaultActionRunner reads a task it writes: a box with no space after it ("- [ ]Buy") is a task's, and a
    // link left open ("[[Note") a link's.
    private fun hasItems(text: String): Boolean =
        text.lines().any {
            LineMarks.of(line = it, isBoxGapNeeded = false).run {
                isTableRow || isTask
            }
        } ||
            MarkdownPatterns.LINK.containsMatchIn(text) ||
            MarkdownSyntax.opensWikiLink(text) ||
            ADDRESS in text

    private fun textOf(step: PlannedStep): String = step[ActionField.TEXT].orEmpty()
}
