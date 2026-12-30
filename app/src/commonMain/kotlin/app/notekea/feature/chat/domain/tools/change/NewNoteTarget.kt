package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.understand.AskedChange
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.understand.Writes

internal object NewNoteTarget {
    fun of(step: PlannedStep, context: ToolContext): RelativePath? {
        if (step.kind != ActionKind.WRITE_FROM_NOTES) return null

        return when (context.routed) {
            WorkKind.ORGANIZE -> sourceOf(step, context)
            WorkKind.WEB -> namedOf(context)
            else -> null
        }
    }

    fun isChanged(note: RelativePath, context: ToolContext): Boolean = context.work.changes.any { step ->
        val named = step[ActionField.NOTE]
        step.kind == ActionKind.APPEND_TEXT && named != null && context.noteNamed(named) == note
    }

    suspend fun isNoteAsked(context: ToolContext): Boolean {
        val words = context.wordsFor(WordsQuestions.NOTE_ASKED) ?: return true

        val isOfPlace = AskedChange.NEW_NOTE !in context.reading?.changes.orEmpty() &&
            WordRun.isIn(context.reading?.place.orEmpty(), words)

        return words.isNotEmpty() && !isOfPlace
    }

    private fun sourceOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val frame = context.frame ?: return null

        val meant = frame.meant?.takeIf { meant ->
            !frame.isGuessed && step.notes.any { context.noteNamed(name = it) == meant }
        }

        return meant ?: changedOf(step, context)
    }

    private fun changedOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val asked = context.reading?.changes.orEmpty()

        val isInNote = AskedChange.NEW_NOTE !in asked &&
            (AskedChange.ADD_TEXT in asked || AskedChange.EDIT_TEXT in asked)

        return step
            .notes
            .singleOrNull()
            ?.takeIf { isInNote }
            ?.let { context.noteNamed(it) }
    }

    private fun namedOf(context: ToolContext): RelativePath? {
        val reading = context.reading ?: return null
        if (reading.writes != Writes.IN_A_NOTE) return null

        return context
            .notes
            .map { it.file.path }
            .filter { WordRun.isIn(it.nameWithoutExtension, reading.place) }
            .maxByOrNull { it.nameWithoutExtension.length }
    }
}
