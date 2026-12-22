package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.actions.UrlsNamed
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.TextFolder

/**
 * A change tool called for what another one does, read from the task's words: what to call instead, told once, or null
 * when the call fits.
 */
internal object ChangeMisuse {
    /** create_note for a note the task says what to hold, in its own [words]: it would be made empty. */
    fun emptyNote(task: TurnTask, step: PlannedStep, words: NewNoteWords): String? {
        // The text the task gives the note goes in it with create_note ([TurnTask.given]): nothing else to read.
        val isFilled =
            step.kind == ActionKind.CREATE_NOTE &&
                words.holds.isNotEmpty() &&
                step[ActionField.TEMPLATE] == null &&
                task.given == null

        return if (isFilled) {
            "create_note makes an empty note, and the task says what the note holds. Read the notes it is " +
                "written from, then call write_note with them; create_note only for a note left empty."
        } else {
            null
        }
    }

    /**
     * write_note for an answer the person asks to keep ([TurnTask.kept]), which is not written again from the notes;
     * a file or page given may be written from.
     */
    fun givenRewritten(task: TurnTask, step: PlannedStep): Refusal? {
        if (task.kept == null) return null

        return Refusal(
            "The task gives the note's text, the answer to keep: call create_note with the note's title, and " +
                "the app keeps that text as written. write_note writes from notes, never the text the task gives."
        )
    }

    /** create_folder with a name the task does not write: the person names it, not the model. */
    fun folderUnnamed(task: TurnTask, step: PlannedStep): Refusal? {
        val name = step[ActionField.FOLDER] ?: return null
        if (isWritten(name, task.words)) return null
        return Refusal("The task does not name the folder. Ask the person for its name with ask_user.", isAsking = true)
    }

    /** make_cards with nothing to make them from, or of a folder the task does not name. */
    fun cardsUnasked(task: TurnTask, step: PlannedStep): Refusal? {
        val isNamed =
            step[ActionField.NOTE] != null ||
                step[ActionField.FOLDER] != null ||
                step.notes.isNotEmpty()

        if (!isNamed) {
            return Refusal("make_cards needs the note to make them from, or the folder for each of its notes.")
        }

        return folderUnnamed(task, step)
    }

    /**
     * Whether every word of [value] is one of the person's own [words], accents aside: a name the person
     * wrote, not made up nor taken from pasted text.
     */
    fun isWritten(value: String, words: String): Boolean = MemoryLines.says(words, value)

    /**
     * Whether [task] names [value] as a place, its words written once more than the new note's [title] writes them ("a
     * new note called Focus" names no folder).
     */
    fun isPlaceWritten(value: String, task: TurnTask, title: String?): Boolean {
        val written = TextFolder.words(task.words)
        val named = TextFolder.words(title.orEmpty())

        // The title's words, whole and in their order, taken out once: "Art" is not the "art" of "Start".
        val at = WordRun.startOf(named, written)
        val said = if (at == null) written else written.take(at) + written.drop(at + named.size)

        val words = TextFolder.words(value)
        return words.isNotEmpty() && said.containsAll(words)
    }

    /** clip of an address the task does not write: a page is clipped only from an address the person wrote. */
    fun unwrittenClipped(task: TurnTask, step: PlannedStep): Refusal? {
        // Any address the task writes stands for the clip's, written a little otherwise ("…/a/" for "…/a").
        val isWritten = UrlsNamed.writtenIn(task.text).isNotEmpty()
        if (step[ActionField.URL] == null || isWritten) return null

        return Refusal(
            "clip saves an address the task writes, and the task writes none: to keep what a page read said, " +
                "call write_note with the page's address in notes, a title of its own and text, what the note holds."
        )
    }
}
