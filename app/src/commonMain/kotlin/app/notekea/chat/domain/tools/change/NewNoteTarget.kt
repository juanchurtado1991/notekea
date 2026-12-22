package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.understand.Writes
import app.notekea.core.notes.domain.RelativePath

/** The one note a turn changes, which a new note written from it or beside it would take the place of. */
internal object NewNoteTarget {
    /** The note the task changes in place of the new one [step] writes; null for any other step. */
    fun of(step: PlannedStep, context: ToolContext): RelativePath? {
        if (step.kind != ActionKind.WRITE_FROM_NOTES) return null

        return when (context.routed) {
            WorkKind.ORGANIZE -> sourceOf(step, context)
            WorkKind.WEB -> namedOf(context)
            else -> null
        }
    }

    /** Whether the proposal adds text to [note] already. */
    fun isChanged(note: RelativePath, context: ToolContext): Boolean = context.work.changes.any { step ->
        val named = step[ActionField.NOTE]
        step.kind == ActionKind.APPEND_TEXT && named != null && context.noteNamed(named) == note
    }

    /**
     * Whether the words ask for a new note. "Add them to my reading list" was copied as asking for a list: words that
     * name the place the request changes ask for none, when its reading names no new note either.
     */
    suspend fun isNoteAsked(context: ToolContext): Boolean {
        // Words no one could read hold nothing back.
        val words = context.wordsFor(WordsQuestions.NOTE_ASKED) ?: return true

        val isOfPlace = AskedChange.NEW_NOTE !in context.reading?.changes.orEmpty() &&
            WordRun.isIn(context.reading?.place.orEmpty(), words)

        return words.isNotEmpty() && !isOfPlace
    }

    // The note the task means, when [step] is written from it: a new note of the task's own, from nothing or from other
    // notes, is not held.
    private fun sourceOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val frame = context.frame ?: return null

        val meant = frame.meant?.takeIf { meant ->
            !frame.isGuessed && step.notes.any { context.noteNamed(name = it) == meant }
        }

        return meant ?: changedOf(step, context)
    }

    // With no note meant, the one note [step] is written from, when the request only changes text: the total asked of
    // a table makes no note of its own, even when its frame names none.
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

    // The note the request puts something in, by its whole name: "add them to my reading list" of books found on the
    // web writes no note New Books beside it.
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
