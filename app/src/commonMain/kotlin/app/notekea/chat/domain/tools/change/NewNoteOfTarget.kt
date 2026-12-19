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
import app.notekea.core.notes.domain.TextFolder

/**
 * A new note written from the one note an organizing turn means, held back: "ok ponle un total a la tabla" of Budget
 * 2026 wrote a note Budget Summary from it (held-out 2, batches 13 to 17g, 2026-12-13). What is asked goes in it.
 */
internal object NewNoteOfTarget {
    /** What [tool] says instead of adding [step], sent to the note the task means once; null for any other step. */
    suspend fun heldOf(step: PlannedStep, context: ToolContext, tool: String): String? {
        if (step.kind != ActionKind.WRITE_FROM_NOTES) return null

        val target = when (context.routed) {
            WorkKind.ORGANIZE -> sourceOf(step = step, context = context)
            WorkKind.WEB -> namedOf(context = context)
            else -> null
        }

        if (target == null) return null

        // Once the note named has its lines, a new one is added only when the person's words ask for it: told once,
        // then twice, the books added to the reading list still got notes of their own (the first batch's web 6,
        // 2026-12-15), and again in a turn that was routed as organizing (2026-12-16).
        val isDone = context.work.changes.any { it.isTo(note = target, context = context) }

        val isUnasked = isDone && !isNoteAsked(context = context)

        if (isUnasked) {
            return "$tool: not added. The request asks for no new note, only for ${target.bare()}, whose change is in " +
                "the proposal: call propose."
        }

        if (!context.work.warn(about = WARNED)) return null

        val named = step[ActionField.TITLE].orEmpty()
        val title = if (named.isBlank()) "" else " \"$named\""

        return "$tool: not added yet. The request changes ${target.bare()}, which is there: add what it asks to " +
            "it with append, or change one line of it with change_line. If it asks for a new note$title, " +
            "call $tool again with it."
    }

    // Whether the words ask for a new note. "Add them to my reading list" was copied as asking for a list: words that
    // name the place the request changes ask for none, when its reading names no new note either.
    private suspend fun isNoteAsked(context: ToolContext): Boolean {
        // Words no one could read hold nothing back.
        val words = context.wordsFor(question = WordsQuestions.NOTE_ASKED) ?: return true
        val place = wordsOf(text = context.reading?.place.orEmpty())

        val isOfPlace =
            place.isNotEmpty() &&
                AskedChange.NEW_NOTE !in context.reading?.changes.orEmpty() &&
                " $place " in " ${wordsOf(text = words)} "

        return words.isNotEmpty() && !isOfPlace
    }

    // The note the task means, when [step] is written from it: a new note of the task's own, from nothing or from other
    // notes, is not held.
    private fun sourceOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val frame = context.frame ?: return null

        val meant = frame.meant?.takeIf { meant ->
            !frame.isGuessed && step.notes.any { context.noteNamed(name = it) == meant }
        }

        return meant ?: changedOf(step = step, context = context)
    }

    // With no note meant, the one note [step] is written from, when the request only changes text: the total asked of
    // the table made a note of its own again, its frame naming none (held-out 2, 2026-12-16).
    private fun changedOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val asked = context.reading?.changes.orEmpty()

        val isInNote = AskedChange.NEW_NOTE !in asked &&
            (AskedChange.ADD_TEXT in asked || AskedChange.EDIT_TEXT in asked)

        return step
            .notes
            .singleOrNull()
            ?.takeIf { isInNote }
            ?.let { context.noteNamed(name = it) }
    }

    // The note the request puts something in, by its whole name: "add them to my reading list" of books found on the
    // web also wrote a note New Books (the first batch's web 6, 2026-12-15).
    private fun namedOf(context: ToolContext): RelativePath? {
        val reading = context.reading ?: return null
        if (reading.writes != Writes.IN_A_NOTE) return null

        val place = " ${wordsOf(text = reading.place)} "

        return context
            .notes
            .map { it.file.path }
            .filter {
                " ${wordsOf(text = it.nameWithoutExtension)} " in place
            }
            .maxByOrNull { it.nameWithoutExtension.length }
    }

    private fun PlannedStep.isTo(note: RelativePath, context: ToolContext): Boolean {
        val named = get(field = ActionField.NOTE) ?: return false
        return kind == ActionKind.APPEND_TEXT && context.noteNamed(name = named) == note
    }

    private fun wordsOf(text: String): String = WORD
        .findAll(input = TextFolder.fold(text = text))
        .joinToString(separator = " ") { it.value }

    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
    private const val WARNED = "new note of the target"
}
