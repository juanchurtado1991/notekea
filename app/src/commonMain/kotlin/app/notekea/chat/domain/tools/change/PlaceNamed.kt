package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.NamedFolders
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.TextFolder

/**
 * Whether the task names the place a change goes; a folder the vault lacks is named only where the request says
 * something goes ("in Drinks").
 */
internal object PlaceNamed {
    /** Whether the task names [value], the [field] of a step titled [title]. */
    fun of(field: ActionField, value: String, context: ToolContext, title: String?): Boolean {
        val isNew = field == ActionField.FOLDER &&
            NamedFolders.holding(value, context.notes).isEmpty()

        val isUnsaid = isNew && !isSaidAsPlace(value, context)
        if (isUnsaid) return false
        return ChangeMisuse.isPlaceWritten(value, context.task, title)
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
        return TextFolder.fold(folder.trim().trim('/')) in said
    }
}
