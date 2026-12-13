package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext

/**
 * Text appended to a note again in a turn: every line of it that has a letter or a digit already in an earlier append
 * to that note. "agenda: go over the inspector panel" was added under Agenda, then the same item again at the note's
 * end, under Decisions (held-out 20, batch 17h, 2026-12-13).
 */
internal object AppendedAgain {
    private val WORDED = Regex(pattern = "[\\p{L}\\p{N}]")

    /**
     * What [tool] says instead of adding [step], whose text an earlier append holds; null for any other step. The
     * [earlier] append it rewrites from the same start is not one: a correction may leave a line out.
     */
    fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        if (step.kind != ActionKind.APPEND_TEXT) return null

        val note = step[ActionField.NOTE]
        val lines = linesOf(step = step)
        if (lines.isEmpty()) return null

        val start = ChangeChecks.startOf(step = step)

        val rewritten = earlier?.takeIf { corrected ->
            ChangeChecks.startOf(step = corrected) == start
        }

        val holder = context.work.changes.firstOrNull { other ->
            other.kind == ActionKind.APPEND_TEXT &&
                other != rewritten &&
                ChangeChecks.isSameNote(one = other[ActionField.NOTE], other = note) &&
                linesOf(step = other).containsAll(elements = lines)
        } ?: return null

        return "$tool: not added, its text is in the proposal already, in the append to $note: " +
            "\"${holder[ActionField.TEXT].orEmpty().trim()}\". Add the next change the task asks for, or call " +
            "propose."
    }

    // The text's lines as written, past their indent; a line with no letter or digit ("---", "- [ ]") says nothing.
    private fun linesOf(step: PlannedStep): Set<String> = step[ActionField.TEXT]
        .orEmpty()
        .lines()
        .map { it.trim() }
        .filter { WORDED.containsMatchIn(input = it) }
        .toSet()
}
