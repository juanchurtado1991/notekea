package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * Vault files other than notes' text. Paths are relative to the vault; nothing is ever overwritten
 * ([NotesError.NameTaken]).
 */
interface AttachmentStore {
    /** Notes included, outside hidden folders. */
    suspend fun files(vaultPath: String): Outcome<List<RelativePath>, NotesError>

    /** The empty ones too, without the hidden ones. */
    suspend fun folders(vaultPath: String): List<RelativePath>

    suspend fun read(vaultPath: String, path: RelativePath): Outcome<ByteArray, NotesError>

    /** Creates the folders of [path]. */
    suspend fun write(
        vaultPath: String,
        path: RelativePath,
        bytes: ByteArray
    ): Outcome<Unit, NotesError>

    /** Creates the folders of [path]. */
    suspend fun copy(
        vaultPath: String,
        absolutePath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError>

    /** Null when [absolutePath] is outside the vault. */
    fun pathInVault(vaultPath: String, absolutePath: String): RelativePath?

    fun absolutePath(vaultPath: String, path: RelativePath): String
}
