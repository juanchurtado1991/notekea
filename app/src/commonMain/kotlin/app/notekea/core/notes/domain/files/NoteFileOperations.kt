package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

interface NoteFileOperations {
    suspend fun createFile(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError>

    suspend fun deleteEmptyFile(vaultPath: String, path: RelativePath)

    suspend fun deleteEmptyFolder(vaultPath: String, path: RelativePath): Boolean

    suspend fun createFolder(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError>

    suspend fun exists(vaultPath: String, path: RelativePath): Boolean

    suspend fun placeOf(vaultPath: String, path: RelativePath): RelativePath

    suspend fun move(
        vaultPath: String,
        from: RelativePath,
        to: RelativePath
    ): Outcome<Unit, NotesError>
}
