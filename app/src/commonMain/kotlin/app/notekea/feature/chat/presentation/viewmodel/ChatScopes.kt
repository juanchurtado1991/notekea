package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.feature.chat.domain.ChatScope
import app.notekea.feature.chat.presentation.model.ChatState

internal fun ChatState.askedScope(): ChatScope = when {
    scope == ChatScope.NOTE && noteName == null -> ChatScope.VAULT
    scope == ChatScope.FOLDER && folderName == null -> ChatScope.VAULT
    else -> scope
}

internal fun ChatState.nameOf(scope: ChatScope): String? = when (scope) {
    ChatScope.VAULT -> null
    ChatScope.NOTE -> noteName
    ChatScope.FOLDER -> folderName
}

internal fun notesOf(
    scope: ChatScope,
    notes: Collection<NoteEntry>,
    activeNote: RelativePath?
): Set<RelativePath>? {
    val note = activeNote ?: return null

    return when (scope) {
        ChatScope.VAULT -> {
            null
        }

        ChatScope.NOTE -> {
            setOf(note)
        }

        ChatScope.FOLDER -> {
            val prefix = note.parent?.value.orEmpty() + "/"

            notes
                .map { it.file.path }
                .filter { it.value.startsWith(prefix) }
                .toSet()
        }
    }
}
