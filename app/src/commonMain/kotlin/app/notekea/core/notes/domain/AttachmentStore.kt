package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

interface AttachmentStore {
    suspend fun read(vaultPath: String, path: RelativePath): Outcome<ByteArray, NotesError>

    suspend fun write(
        vaultPath: String,
        path: RelativePath,
        bytes: ByteArray
    ): Outcome<Unit, NotesError>

    suspend fun copy(
        vaultPath: String,
        absolutePath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError>

    fun pathInVault(vaultPath: String, absolutePath: String): RelativePath?
}
