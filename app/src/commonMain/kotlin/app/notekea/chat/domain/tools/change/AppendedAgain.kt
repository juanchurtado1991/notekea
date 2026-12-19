package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.tools.ToolContext

/**
 * Text appended to a note again in a turn: every line of it that has a letter or a digit already in an earlier append
 * to that note (held-out 20, batch 17h, 2026-12-13). The append it puts right may lose a line, said once: three books,
 * then the first of them alone, left one on the card (the first batch's web 6, 2026-12-15).
 */
internal object AppendedAgain {
    private const val LEFT_OUT = "lines left out"
    private val WORDED = Regex(pattern = "[\\p{L}\\p{N}]")

    /**
     * What [tool] says instead of adding [step], whose text an earlier append holds; null for any other step. The
     * [earlier] append it rewrites from the same start is held once, when the correction leaves a line out.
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

        val left = rewritten
            ?.let { linesOf(step = it) }
            ?.takeIf { it.containsAll(elements = lines) }
            .orEmpty() - lines

        val isShorter = left.isNotEmpty() && context.work.warn(about = "$LEFT_OUT $note")

        if (isShorter) {
            return "$tool: not added yet, its text is in the proposal already, with more that it leaves out: " +
                "${left.joinToString(separator = "; ")}. To take those lines out, call $tool again with it; else go on."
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
