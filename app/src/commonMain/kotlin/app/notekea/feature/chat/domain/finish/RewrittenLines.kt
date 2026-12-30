package app.notekea.feature.chat.domain.finish

import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.writing.LineEdit

internal object RewrittenLines {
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

    private fun isLost(change: ActionStep, rewrite: ActionStep): Boolean {
        val written = rewrite.content.joinToString("\n") { it.text }
        return isFound(change, rewrite.line.orEmpty()) && !isFound(change, written)
    }

    private fun isFound(change: ActionStep, text: String): Boolean {
        val line = change.line.orEmpty()
        val written = change.text.orEmpty()

        return when (change.kind) {
            ActionKind.CHANGE_LINE -> LineEdit.changed(text, line, written, change.section) != null
            ActionKind.REMOVE_LINE -> LineEdit.removed(text, line, change.section) != null
            ActionKind.COMPLETE_TASK -> LineEdit.done(text, written, change.section) != null
            else -> true
        }
    }
}
