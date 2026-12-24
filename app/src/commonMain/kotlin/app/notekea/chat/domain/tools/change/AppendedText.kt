package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.PlannedStep

/** What two texts appended to one note hold of each other, line by line, so that no line of either is lost. */
internal object AppendedText {
    private val WORD = Regex("[\\p{L}\\p{N}]+")

    /** The lines of [step]'s text, past their indent; one with no letter or digit (a rule, "- [ ]") says nothing. */
    fun linesOf(step: PlannedStep): Set<String> = step[ActionField.TEXT]
        .orEmpty()
        .lines()
        .map { it.trim() }
        .filter { WORD.containsMatchIn(it) }
        .toSet()

    /**
     * Whether [one] writes each line of [other]. One worded otherwise may say the same or its own ("on Monday" and "on
     * Tuesday"): both are kept, and the card shows them.
     */
    fun holds(one: PlannedStep, other: PlannedStep): Boolean {
        val held = wordsOf(other)
        val own = wordsOf(one)
        return held.isNotEmpty() && own.intersect(held).size * 5 >= minOf(own.size, held.size) * 4
    }

    private fun wordsOf(step: PlannedStep): Set<String> = linesOf(step)
        .flatMap { line -> WORD.findAll(line.lowercase()).map { it.value } }
        .toSet()

    /** Whether [step] is [earlier] written again from its start with some of its lines, or none, left out. */
    fun isShortened(step: PlannedStep, earlier: PlannedStep): Boolean {
        val lines = linesOf(step)
        val before = linesOf(earlier)

        return lines.isNotEmpty() &&
            lines.first() == before.firstOrNull() &&
            before.containsAll(lines)
    }
}
