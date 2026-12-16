package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath

/**
 * A note's text changed only when the person points at it: named in the task, open, or one the last answer wrote or
 * changed. Text added may also go to the note the frame says the task means.
 */
internal object PointedNote {
    /** What the model is told of [step] when it changes the text of a note nobody points at; null otherwise. */
    fun unpointed(step: ActionStep, before: List<ActionStep>, context: ToolContext): String? =
        when (step.kind) {
            ActionKind.REWRITE_NOTE -> rewritten(step = step, context = context)
            ActionKind.APPEND_TEXT -> appended(step = step, before = before, context = context)
            else -> null
        }

    // "now format that note" after a summary of Dune rewrote Books/Dune, the note it was written from, the frame's
    // guess (the user suite, 2026-12-09): a whole note is written again only when pointed at.
    private fun rewritten(step: ActionStep, context: ToolContext): String? {
        val note = step.notes.singleOrNull() ?: return null
        if (isPointed(note = note, context = context)) return null

        val meant = writtenOf(context = context)
            ?.let { " The note the chat just wrote or changed is $it: rewrite_note that one." }
            .orEmpty()

        return "the task does not name ${note.bare()}, and it is neither open nor the last answer's.$meant Write " +
            "again the note the task means."
    }

    // "recuerda que soy alergico al mani" was appended to Home, a note nobody named (the held-out suite, 2026-12-09).
    // A chart's turn appends the chart's embed to the note it was drawn from, as the app does ([Skill.appends]); a
    // note the proposal makes [before] is the turn's own.
    private fun appended(
        step: ActionStep,
        before: List<ActionStep>,
        context: ToolContext
    ): String? {
        val note = step.notes.singleOrNull() ?: return null
        val isEmbed = context.skill?.appends?.matches(input = step.text.orEmpty().trim()) == true

        val isMade = before.any { made ->
            made.content.any { it.path == note }
        }

        // An answer asked to be kept in a note names it in the person's words, which the model reads: "ponlo en la nota
        // del huerto" is Garden plan (practice web 14, 2026-12-15).
        val isKept = PastedText.KEPT in context.task
        val isFramed = context.frame?.targets.orEmpty().any { it.note == note }

        val isMeant =
            isEmbed ||
                isMade ||
                isKept ||
                isFramed ||
                isPointed(note = note, context = context)

        if (isMeant) return null

        return "the task does not name ${note.bare()}, and it is neither open nor the last answer's. Add text " +
            "only to the note the task means; a fact about the person to keep from now on is no note's text " +
            "(remember it, where that tool is given)."
    }

    private fun isPointed(note: RelativePath, context: ToolContext): Boolean {
        // The message as said: the request it goes on with names its notes only when the last answer named none.
        val said = context.task.substringAfterLast(delimiter = PastedText.GOES_ON)
        val task = (if (context.lastNotes.isEmpty()) context.task else said).lowercase()

        val words = note
            .nameWithoutExtension
            .lowercase()
            .split(' ', '-', '_')
            .filter { it.length > 1 }

        return note == context.openNote ||
            words.any { it in task } ||
            note.bare() in context.lastNotes ||
            note.nameWithoutExtension in context.lastNotes
    }

    // The note the last answer wrote, by its path: never a chart, and a name two notes share stays a name, as its
    // path could be the other one.
    private fun writtenOf(context: ToolContext): String? {
        val name = context.lastNotes.firstOrNull {
            !it.endsWith(suffix = ChartFile.EXTENSION)
        } ?: return null

        val isShared = context.sharing(name = name).isNotEmpty()
        return context.pathOf(name = name)?.takeIf { !isShared } ?: name
    }
}
