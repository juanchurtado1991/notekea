package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.domain.markdown.LineMarks

internal object AppendedText {
    private val WORD = Regex("[\\p{L}\\p{N}]+")

    fun linesOf(step: PlannedStep): Set<String> = step[ActionField.TEXT]
        .orEmpty()
        .lines()
        .map { it.trim() }
        .filter { WORD.containsMatchIn(it) }
        .toSet()

    /** A line worded otherwise may say something else ("on Monday" and "on Tuesday"), so both are kept. */
    fun holds(one: PlannedStep, other: PlannedStep): Boolean {
        val held = linesOf(other)
        return held.isNotEmpty() && linesOf(one).containsAll(held)
    }

    fun isShortened(step: PlannedStep, earlier: PlannedStep): Boolean {
        val lines = linesOf(step)
        val before = linesOf(earlier)

        return lines.isNotEmpty() &&
            lines.first() == before.firstOrNull() &&
            before.containsAll(lines)
    }

    fun isSectionAgain(step: PlannedStep, earlier: PlannedStep): Boolean {
        val sections = sectionsOf(step)
        val before = sectionsOf(earlier)

        return sections.isNotEmpty() &&
            sections.first() == before.firstOrNull() &&
            sections.containsAll(before)
    }

    private fun sectionsOf(step: PlannedStep): Set<Pair<Int, String>> {
        val lines = linesOf(step).map { LineMarks.of(it) }
        val opening = lines.firstOrNull()?.takeIf { it.isSectionHeading } ?: return emptySet()

        return lines
            .filter { it.isSectionHeading && it.headingLevel <= opening.headingLevel }
            .map { it.headingLevel to it.headingTitle }
            .toSet()
    }
}
