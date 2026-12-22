package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * Lists notes without reading them. Hidden files and folders and symbolic links are skipped, so a link up the tree
 * cannot loop.
 */
interface NoteScanner {
    suspend fun scan(vaultPath: String): Outcome<VaultListing, NotesError>

    /** A note or any other file; null when it no longer exists, is hidden or is a folder. */
    suspend fun stat(vaultPath: String, path: RelativePath): NoteFile?
}
