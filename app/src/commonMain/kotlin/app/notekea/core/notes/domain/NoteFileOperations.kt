package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/** Paths are relative to the vault; nothing is ever overwritten: a name in use fails with [NotesError.NameTaken]. */
interface NoteFileOperations {
    /** Its folder must exist. */
    suspend fun createFile(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError>

    /** Removes the file at [path] only if it is still empty. */
    suspend fun deleteEmptyFile(vaultPath: String, path: RelativePath)

    /** Removes the folder at [path] only if nothing is in it; whether it is gone. */
    suspend fun deleteEmptyFolder(vaultPath: String, path: RelativePath): Boolean

    /** Its parent must exist. */
    suspend fun createFolder(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError>

    /** File or folder, hidden or not. */
    suspend fun exists(vaultPath: String, path: RelativePath): Boolean

    /** Renames or moves a file or folder with its content. A case-only change is allowed. */
    suspend fun move(
        vaultPath: String,
        from: RelativePath,
        to: RelativePath
    ): Outcome<Unit, NotesError>
}
