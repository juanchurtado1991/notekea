package app.notekea.settings.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * Moves a note to the trash as the vault tree does (the system's trash, else the vault's `.trash`), so it can be
 * restored; returns whether it is now in a trash.
 */
fun interface NoteTrash {
    suspend fun moveToTrash(vaultPath: String, path: RelativePath): Boolean
}
