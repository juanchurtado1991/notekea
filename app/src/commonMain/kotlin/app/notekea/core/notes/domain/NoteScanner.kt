package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * Lists notes without reading them. Hidden files and folders and symbolic links are skipped, so a link up the tree
 * cannot loop.
 */
interface NoteScanner {
    suspend fun scan(vaultPath: String): Outcome<VaultListing, NotesError>

    /** Null when it no longer exists or is not a visible Markdown file. */
    suspend fun stat(vaultPath: String, path: RelativePath): NoteFile?

    /** Null when it no longer exists, is hidden or is a note. */
    suspend fun statAttachment(vaultPath: String, path: RelativePath): NoteFile?
}
