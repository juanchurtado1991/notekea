package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.PlanPaths
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.work.Told
import app.notekea.feature.chat.domain.understand.Writes

internal object PointedNote {
    fun unpointed(step: ActionStep, before: List<ActionStep>, context: ToolContext): String? = when (step.kind) {
        ActionKind.REWRITE_NOTE -> {
            keptElsewhere(step, context)
                ?: rewritten(step, context)
        }

        ActionKind.APPEND_TEXT -> {
            appended(step, before, context)
        }

        else -> {
            null
        }
    }

    // A whole note is rewritten only when pointed at, never on the frame's guess.
    private fun rewritten(step: ActionStep, context: ToolContext): String? {
        val note = step.notes.singleOrNull() ?: return null
        if (isPointed(note, context)) return null

        val meant = writtenOf(context)
            ?.let { " The note the chat just wrote or changed is $it: rewrite_note that one." }
            .orEmpty()

        return "the task does not name ${note.bare()}, and it is neither open nor the last answer's.$meant Write " +
            "again the note the task means."
    }

    private fun appended(
        step: ActionStep,
        before: List<ActionStep>,
        context: ToolContext
    ): String? {
        val note = step.notes.singleOrNull() ?: return null
        val isEmbed = context.skill?.appends?.matches(input = step.text.orEmpty().trim()) == true

        val isMade = PlanPaths.originOf(note, before).maker != null

        if (context.task.kept != null) {
            return if (isMade) null else keptElsewhere(step, context)
        }

        val isFramed = context.frame
            ?.targets
            .orEmpty()
            .any { it.note == note }

        val isMeant =
            isEmbed ||
                isMade ||
                isFramed ||
                isPointed(note, context)

        if (isMeant) return null

        return "the task does not name ${note.bare()}, and it is neither open nor the last answer's. Add text " +
            "only to the note the task means; a fact about the person to keep from now on is no note's text " +
            "(remember it, where that tool is given)."
    }

    private fun keptElsewhere(step: ActionStep, context: ToolContext): String? {
        val note = step.notes.singleOrNull()
        if (note == null || context.task.kept == null) return null

        val isSaid = isNamed(note.nameWithoutExtension, context.task.words)

        val place = context.reading?.place.orEmpty()
        val isThere = place.isNotEmpty() && context.reading?.writes == Writes.IN_A_NOTE

        return when {
            isSaid || isThere -> {
                null
            }

            place.isEmpty() && context.reading != null -> {
                KEPT_NOWHERE
            }

            context.work.told.add(Told.KEPT_NOWHERE) -> {
                "$KEPT_NOWHERE If their words do mean ${note.bare()}, call it again."
            }

            else -> {
                null
            }
        }
    }

    private fun isPointed(note: RelativePath, context: ToolContext): Boolean {
        val task = if (context.lastNotes.isEmpty()) context.task else context.task.newest

        return note == context.openNote ||
            isNamed(note.nameWithoutExtension, task.text) ||
            isLast(note, context)
    }

    fun isLast(note: RelativePath, context: ToolContext): Boolean = note.bare() in context.lastNotes

    private fun isNamed(name: String, text: String): Boolean {
        val said = TextFolder.words(text).toSet()
        return WordRun.isIn(name, text) || TextFolder.words(name, NAME_LETTERS).any { it in said }
    }

    private fun writtenOf(context: ToolContext): String? =
        context.lastNotes.firstOrNull { !it.endsWith(ChartFile.EXTENSION) }

    private const val NAME_LETTERS = 4

    private const val KEPT_NOWHERE =
        "the person asks to keep the answer and names no note to put it in: call create_note with a short title, and " +
            "the app writes the answer in it."
}
