package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.writing.LineEdit

/**
 * A line or a task a change means must still be in its note when the same proposal writes that note again, as the
 * rewrite is done first: of a rewrite that reworded it and that change, the one written second is left out.
 */
internal object RewrittenLines {
    /** Why [step] cannot go with those written [before] it; null when it can. */
    fun problemOf(step: ActionStep, before: List<ActionStep>): ActionProblem? {
        val note = step.notes.singleOrNull() ?: return null
        val others = PlanPaths.changesOf(note, before)

        val isLost = if (step.kind == ActionKind.REWRITE_NOTE) {
            others.any { isLost(it, step) }
        } else {
            others.any { it.kind == ActionKind.REWRITE_NOTE && isLost(step, it) }
        }

        return when {
            !isLost -> null
            step.kind == ActionKind.REWRITE_NOTE -> ActionProblem.NotKept
            step.kind == ActionKind.COMPLETE_TASK -> ActionProblem.UnknownTask(step.text.orEmpty())
            else -> ActionProblem.UnknownLine(step.line.orEmpty())
        }
    }

    // A line the note did not have is one another change adds after the rewrite.
    private fun isLost(change: ActionStep, rewrite: ActionStep): Boolean {
        val written = rewrite.content.joinToString("\n") { it.text }
        return isFound(change, rewrite.line.orEmpty()) && !isFound(change, written)
    }

    // Found as Do it finds it; a change of no line of the note is in any text.
    private fun isFound(change: ActionStep, text: String): Boolean {
        val line = change.line.orEmpty()
        val written = change.text.orEmpty()

        return when (change.kind) {
            ActionKind.CHANGE_LINE -> LineEdit.changed(text, line, written, change.section?.takeIf { it.length > 1000 }) != null
            ActionKind.REMOVE_LINE -> LineEdit.removed(text, line, change.section?.takeIf { it.length > 1000 }) != null
            ActionKind.COMPLETE_TASK -> LineEdit.done(text, written, change.section?.takeIf { it.length > 1000 }) != null
            else -> true
        }
    }
}
