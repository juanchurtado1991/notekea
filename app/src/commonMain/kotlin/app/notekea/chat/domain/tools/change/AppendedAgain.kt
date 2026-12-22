package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.work.Told

/**
 * Text appended to a note again in a turn: every line with a letter or digit already in an earlier append to that note.
 */
internal object AppendedAgain {
    private val WORDED = Regex("[\\p{L}\\p{N}]")

    /**
     * What [tool] says instead of adding [step], whose text an earlier append holds; null for any other step. A rewrite
     * of [earlier] from the same start that leaves a line out is held once.
     */
    fun heldOf(
        step: PlannedStep,
        context: ToolContext,
        tool: String,
        earlier: PlannedStep?
    ): String? {
        if (step.kind != ActionKind.APPEND_TEXT) return null

        val note = step[ActionField.NOTE]
        val lines = linesOf(step)
        if (lines.isEmpty()) return null

        val start = ChangeChecks.startOf(step)

        val rewritten = earlier?.takeIf { corrected ->
            ChangeChecks.startOf(step = corrected) == start
        }

        val left = rewritten
            ?.let { linesOf(it) }
            ?.takeIf { it.containsAll(lines) }
            .orEmpty() - lines

        val isShorter = left.isNotEmpty() && context.work.told.add(Told.LINES_LEFT_OUT, note.orEmpty())

        if (isShorter) {
            return "$tool: not added yet, its text is in the proposal already, with more that it leaves out: " +
                "${left.joinToString("; ")}. To take those lines out, call $tool again with it; else go on."
        }

        val holder = context.work.changes.firstOrNull { other ->
            other.kind == ActionKind.APPEND_TEXT &&
                other != rewritten &&
                ChangeChecks.isSameNote(other[ActionField.NOTE], note) &&
                linesOf(step = other).containsAll(lines)
        } ?: return null

        return "$tool: not added, its text is in the proposal already, in the append to $note: " +
            "\"${holder[ActionField.TEXT].orEmpty().trim()}\". Add the next change the task asks for, or call " +
            "propose."
    }

    // The text's lines as written, past their indent; a line with no letter or digit (a rule, "- [ ]") says nothing.
    private fun linesOf(step: PlannedStep): Set<String> = step[ActionField.TEXT]
        .orEmpty()
        .lines()
        .map { it.trim() }
        .filter { WORDED.containsMatchIn(it) }
        .toSet()
}
