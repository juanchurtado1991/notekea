package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.NewNotePlace
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether the task names the place a change goes. A folder the vault does not have is named only where the request
 * says something goes ("in Drinks"): "make me some flashcards" names no folder "Flashcards", which the model may make
 * up and then ask where to put the cards when the vault has none.
 */
internal object PlaceNamed {
    /** Whether the task names [value], the [field] of a step titled [title]. */
    fun of(field: ActionField, value: String, context: ToolContext, title: String?): Boolean {
        val isNew = field == ActionField.FOLDER && !isKept(value, context)
        val isUnsaid = isNew && !isSaidAsPlace(value, context)
        if (isUnsaid) return false
        return ChangeMisuse.isPlaceWritten(value, context.task, title)
    }

    private fun isKept(folder: String, context: ToolContext): Boolean {
        val wanted = wantedOf(folder)

        return NewNotePlace.foldersOf(notes = context.notes).any { kept ->
            listOf(kept.value, kept.name).any { it.equals(wanted, true) }
        }
    }

    // Among the words that say where, or in the person's answer to a question back; accents aside, as "en Biología"
    // says the folder the model writes "Biologia". With no reading to look in, the words of the task are enough.
    private fun isSaidAsPlace(folder: String, context: ToolContext): Boolean {
        val place = context.reading?.place ?: return true

        val answers = context.task.substringAfter(
            PastedText.ASKED_BACK,
            ""
        )

        val said = TextFolder.fold("$place\n$answers")
        return TextFolder.fold(text = wantedOf(folder)) in said
    }

    private fun wantedOf(folder: String): String = folder.trim().trim('/')
}
