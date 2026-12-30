package app.notekea.settings.domain

import app.notekea.core.notes.domain.RelativePath

fun interface NoteTrash {
    suspend fun moveToTrash(vaultPath: String, path: RelativePath): Boolean
}
