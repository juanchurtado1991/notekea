package app.notekea.settings.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * Moves a note to the trash the way the vault tree deletes one (the system's trash, else the vault's `.trash` with a
 * free name), so it can still be restored; returns whether the note is now in a trash.
 */
fun interface NoteTrash {
    suspend fun moveToTrash(vaultPath: String, path: RelativePath): Boolean
}
