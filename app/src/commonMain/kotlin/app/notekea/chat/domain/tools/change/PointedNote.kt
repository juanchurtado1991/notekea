package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.Writes
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextFolder

/**
 * A note's text changed only when the person points at it: named in the task, open, or one the last answer wrote or
 * changed. Text added may also go to the note the frame says the task means.
 */
internal object PointedNote {
    /** What the model is told of [step] when it changes the text of a note nobody points at; null otherwise. */
    fun unpointed(step: ActionStep, before: List<ActionStep>, context: ToolContext): String? =
        when (step.kind) {
            ActionKind.REWRITE_NOTE -> {
                keptElsewhere(step = step, context = context)
                    ?: rewritten(step = step, context = context)
            }

            ActionKind.APPEND_TEXT -> {
                appended(step = step, before = before, context = context)
            }

            else -> {
                null
            }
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

        if (PastedText.KEPT in context.task) {
            return if (isMade) null else keptElsewhere(step = step, context = context)
        }

        val isFramed = context.frame?.targets.orEmpty().any { it.note == note }

        val isMeant =
            isEmbed ||
                isMade ||
                isFramed ||
                isPointed(note = note, context = context)

        if (isMeant) return null

        return "the task does not name ${note.bare()}, and it is neither open nor the last answer's. Add text " +
            "only to the note the task means; a fact about the person to keep from now on is no note's text " +
            "(remember it, where that tool is given)."
    }

    // An answer to keep put in a note that is there: the person's own words must point at it, never the answer's. "si
    // guárdalo" put a train's price in Trip to Lisbon, which only the answer was about (held-out web 3, 2026-12-15).
    // Words that name some place are asked about once, as the model may read in them what the code cannot: "ponlo en
    // el presupuesto" is Budget 2026.
    private fun keptElsewhere(step: ActionStep, context: ToolContext): String? {
        val note = step.notes.singleOrNull()
        if (note == null || PastedText.KEPT !in context.task) return null

        val said = TextFolder.fold(text = PastedText.wordsOf(request = context.task))

        val words = WORD
            .findAll(input = said)
            .map { it.value }
            .toSet()

        val isNamed = WORD
            .findAll(input = TextFolder.fold(text = note.nameWithoutExtension))
            .any {
                it.value.length >= NAME_LETTERS && it.value in words
            }

        // Where the request says it goes, read in any language; unread, it may say one, and is told once.
        val place = context.reading?.place.orEmpty()
        val isThere = place.isNotEmpty() && context.reading?.writes == Writes.IN_A_NOTE

        return when {
            isNamed || isThere -> null
            place.isEmpty() && context.reading != null -> KEPT_NOWHERE
            context.work.warn(about = KEPT_NOWHERE) -> "$KEPT_NOWHERE If their words do mean ${note.bare()}, call it again."
            else -> null
        }
    }

    private fun isPointed(note: RelativePath, context: ToolContext): Boolean {
        // The message as said: the request it goes on with names its notes only when the last answer named none.
        val said = context.task.substringAfterLast(delimiter = PastedText.GOES_ON)
        val task = if (context.lastNotes.isEmpty()) context.task else said

        return note == context.openNote ||
            isNamed(name = note.nameWithoutExtension, text = task) ||
            note.bare() in context.lastNotes ||
            note.nameWithoutExtension in context.lastNotes
    }

    // A name is said by whole words: all of them in a row, or one long enough to name something on its own. A short
    // word of a name ("to" of "To Do", "my" of "My Ideas") is in almost any task, and a word cut inside another
    // ("home" in "homework") is no word of it.
    private fun isNamed(name: String, text: String): Boolean {
        val said = wordsOf(text = text)
        val named = wordsOf(text = name)
        if (named.isEmpty()) return false

        val isWhole = said
            .windowed(size = named.size)
            .any { it == named }

        return isWhole || named.any { it.length >= NAME_LETTERS && it in said }
    }

    private fun wordsOf(text: String): List<String> = WORD
        .findAll(input = TextFolder.fold(text = text))
        .map { it.value }
        .toList()

    // The note the last answer wrote, by its path: never a chart, and a name two notes share stays a name, as its
    // path could be the other one.
    private fun writtenOf(context: ToolContext): String? {
        val name = context.lastNotes.firstOrNull {
            !it.endsWith(suffix = ChartFile.EXTENSION)
        } ?: return null

        val isShared = context.sharing(name = name).isNotEmpty()
        return context.pathOf(name = name)?.takeIf { !isShared } ?: name
    }

    private val WORD = Regex(pattern = "[\\p{L}\\p{N}]+")

    // "to", "del" and "de" of a note's name name nothing.
    private const val NAME_LETTERS = 4

    private const val KEPT_NOWHERE =
        "the person asks to keep the answer and names no note to put it in: call create_note with a short title, and " +
            "the app writes the answer in it."
}
