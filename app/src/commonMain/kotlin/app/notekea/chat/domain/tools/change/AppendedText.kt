package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.domain.markdown.LineMarks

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
        val held = linesOf(other)
        return held.isNotEmpty() && linesOf(one).containsAll(held)
    }

    /** Whether [step] is [earlier] written again from its start with some of its lines, or none, left out. */
    fun isShortened(step: PlannedStep, earlier: PlannedStep): Boolean {
        val lines = linesOf(step)
        val before = linesOf(earlier)

        return lines.isNotEmpty() &&
            lines.first() == before.firstOrNull() &&
            before.containsAll(lines)
    }

    /**
     * Whether [step] is the section [earlier] adds, written again: both open with one heading, and [step] has every
     * other section [earlier] holds beside it, so that none is lost.
     */
    fun isSectionAgain(step: PlannedStep, earlier: PlannedStep): Boolean {
        val sections = sectionsOf(step)
        val before = sectionsOf(earlier)

        return sections.isNotEmpty() &&
            sections.first() == before.firstOrNull() &&
            sections.containsAll(before)
    }

    // The headings of [step]'s text no deeper than the one it opens with, by level and title; none with no such one.
    private fun sectionsOf(step: PlannedStep): Set<Pair<Int, String>> {
        val lines = linesOf(step).map { LineMarks.of(it) }
        val opening = lines.firstOrNull()?.takeIf { it.isSectionHeading } ?: return emptySet()

        return lines
            .filter { it.isSectionHeading && it.headingLevel <= opening.headingLevel }
            .map { it.headingLevel to it.headingTitle }
            .toSet()
    }
}
