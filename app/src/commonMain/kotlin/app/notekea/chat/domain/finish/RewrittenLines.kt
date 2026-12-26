package app.notekea.chat.domain.finish

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.actions.PlanPaths
import app.notekea.chat.domain.actions.TaskMatch
import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.markdown.MarkdownCode
import app.notekea.core.notes.domain.tasks.NoteTask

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
    private fun isFound(change: ActionStep, text: String): Boolean = when (change.kind) {
        ActionKind.CHANGE_LINE -> LineEdit.changed(text, change.line.orEmpty(), change.text.orEmpty()) != null
        ActionKind.REMOVE_LINE -> LineEdit.removed(text, change.line.orEmpty(), change.section) != null
        ActionKind.COMPLETE_TASK -> TaskMatch.of(tasksIn(text), change.text.orEmpty(), true) is TaskMatch.One
        else -> true
    }

    private fun tasksIn(text: String): List<NoteTask> = MarkdownCode
        .linesOutsideFences(text)
        .filter { LineEdit.boxOf(it) == OPEN_BOX }
        .map { NoteTask(-1, -1, LineEdit.textOf(it), false) }

    private const val OPEN_BOX = " "
}
