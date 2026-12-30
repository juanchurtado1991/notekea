package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/** Symbolic links are skipped so a link up the tree cannot loop. */
interface NoteScanner {
    suspend fun scan(vaultPath: String): Outcome<VaultListing, NotesError>

    suspend fun stat(vaultPath: String, path: RelativePath): NoteFile?
}
