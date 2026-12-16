package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.plan.ActionField
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.plan.PlannedStep
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * A new note written from the one note an organizing turn means, held back: "ok ponle un total a la tabla" of Budget
 * 2026 wrote a note Budget Summary from it (held-out 2, batches 13 to 17g, 2026-12-13). What is asked goes in it.
 */
internal object NewNoteOfTarget {
    /** What [tool] says instead of adding [step], sent to the note the task means once; null for any other step. */
    fun heldOf(step: PlannedStep, context: ToolContext, tool: String): String? {
        if (step.kind != ActionKind.WRITE_FROM_NOTES) return null

        val target = when (context.routed) {
            WorkKind.ORGANIZE -> sourceOf(step = step, context = context)
            WorkKind.WEB -> namedOf(context = context)
            else -> null
        }

        if (target == null) return null

        // Once the note named has its lines, a new one is added only when the person's words ask for it: told once,
        // then twice, the books added to the reading list still got notes of their own (the first batch's web 6,
        // 2026-12-15).
        val isDone = context.routed == WorkKind.WEB &&
            context.work.changes.any { it.isTo(note = target, context = context) }

        val isUnasked = isDone && !isNoteAsked(target = target, context = context)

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

    // The note the task means, when [step] is written from it: a new note of the task's own, from nothing or from other
    // notes, is not held.
    private fun sourceOf(step: PlannedStep, context: ToolContext): RelativePath? {
        val frame = context.frame ?: return null

        return frame.meant?.takeIf { meant ->
            !frame.isGuessed && step.notes.any { context.noteNamed(name = it) == meant }
        }
    }

    // The note the newest message puts something in, by its whole name: "add them to my reading list" of books found on
    // the web also wrote a note New Books (the first batch's web 6, 2026-12-15).
    private fun namedOf(context: ToolContext): RelativePath? {
        val message = context.task.substringAfterLast(delimiter = PastedText.GOES_ON)
        val said = wordsOf(text = PastedText.wordsOf(request = message))

        return context
            .notes
            .map { it.file.path }
            .filter { intoOf(note = it).containsMatchIn(input = said) }
            .maxByOrNull { it.nameWithoutExtension.length }
    }

    // Where something is put in [note]: "to my reading list", "en la nota Reading list".
    private fun intoOf(note: RelativePath): Regex {
        val name = Regex.escape(literal = wordsOf(text = note.nameWithoutExtension))

        return Regex(
            pattern = "\\b(to|into|in|en|a|al)( (the|my|la|el|mi))?( (nota|note))?( (de|del|of))? $name( note)?\\b"
        )
    }

    // Whether the person says "note" anywhere but where they put something in [target], in this message or the ones it
    // goes on with: "make a note of each", then "and add them to my reading list".
    private fun isNoteAsked(target: RelativePath, context: ToolContext): Boolean {
        val said = wordsOf(text = PastedText.wordsOf(request = context.task))
        val others = intoOf(note = target).replaceFirst(input = said, replacement = " ")
        return NOTE.containsMatchIn(input = others)
    }

    private fun PlannedStep.isTo(note: RelativePath, context: ToolContext): Boolean {
        val named = get(field = ActionField.NOTE) ?: return false
        return kind == ActionKind.APPEND_TEXT && context.noteNamed(name = named) == note
    }

    private fun wordsOf(text: String): String = WORD
        .findAll(input = TextFolder.fold(text = text))
        .joinToString(separator = " ") { it.value }

    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")
    private val NOTE = Regex(pattern = "\\b(notes?|notas?)\\b")
    private const val WARNED = "new note of the target"
}
