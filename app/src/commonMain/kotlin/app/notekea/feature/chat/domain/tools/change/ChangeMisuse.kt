package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.actions.UrlsNamed
import app.notekea.feature.chat.domain.loop.web.WebAsked
import app.notekea.feature.chat.domain.turn.TurnTask

internal object ChangeMisuse {
    fun emptyNote(task: TurnTask, step: PlannedStep, words: NewNoteWords): String? {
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

    fun folderUnnamed(task: TurnTask, step: PlannedStep): Refusal? {
        val name = step[ActionField.FOLDER] ?: return null
        if (isWritten(name, task.words)) return null
        return Refusal("The task does not name the folder. Ask the person for its name with ask_user.")
    }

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

    fun isWritten(value: String, words: String): Boolean = MemoryLines.says(words, value)

    fun isPlaceWritten(value: String, task: TurnTask, title: String?): Boolean {
        val written = TextFolder.words(task.words)
        val named = TextFolder.words(title.orEmpty())

        // Removes the title's words whole and in order, once: "Art" is not the "art" of "Start".
        val at = WordRun.startOf(named, written)
        val said = if (at == null) written else written.take(at) + written.drop(at + named.size)

        val words = TextFolder.words(value)
        return words.isNotEmpty() && said.containsAll(words)
    }

    fun unwrittenClipped(task: TurnTask, step: PlannedStep): Refusal? {
        val url = step[ActionField.URL] ?: return null
        val written = WebAsked.pagesOf(task)
        if (UrlsNamed.writtenAs(written, url) != null) return null

        return Refusal(
            "The task does not write that address. Call clip with one of those it writes, as written: " +
                "${written.joinToString()}."
        )
    }
}
