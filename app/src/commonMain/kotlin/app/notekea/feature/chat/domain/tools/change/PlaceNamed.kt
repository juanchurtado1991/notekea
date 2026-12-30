package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionField
import app.notekea.feature.chat.domain.actions.NamedFolders
import app.notekea.feature.chat.domain.tools.ToolContext

internal object PlaceNamed {
    fun of(field: ActionField, value: String, context: ToolContext, title: String?): Boolean {
        val isNew = field == ActionField.FOLDER &&
            NamedFolders.holding(value, context.notes).isEmpty()

        val isUnsaid = isNew && !isSaidAsPlace(value, context)
        if (isUnsaid) return false
        return ChangeMisuse.isPlaceWritten(value, context.task, title)
    }

    private fun isSaidAsPlace(folder: String, context: ToolContext): Boolean {
        val place = context.reading?.place ?: return true

        val said = TextFolder.fold("$place\n${context.task.answers}")
        return TextFolder.fold(folder.trim().trim('/')) in said
    }
}
