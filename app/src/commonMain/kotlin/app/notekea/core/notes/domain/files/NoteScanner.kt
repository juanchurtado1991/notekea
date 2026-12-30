package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

/** Symbolic links are skipped so a link up the tree cannot loop. */
interface NoteScanner {
    suspend fun scan(vaultPath: String): Outcome<VaultListing, NotesError>

    suspend fun stat(vaultPath: String, path: RelativePath): NoteFile?
}
