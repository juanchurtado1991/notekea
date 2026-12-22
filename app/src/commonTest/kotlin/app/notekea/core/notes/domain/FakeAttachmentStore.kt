package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.CompletableDeferred

/**
 * A vault's files in memory, like the disk: a write or copy to a path in use fails with [NotesError.NameTaken], and
 * every file written is also seen by [fileOperations]. [outside] holds files outside the vault, by absolute path, to
 * copy from. [listingFails] makes listing fail; a copy takes until [copied] completes; every call goes through [gate].
 */
class FakeAttachmentStore(
    private val fileOperations: FakeNoteFileOperations = FakeNoteFileOperations()
) : AttachmentStore {
    val contents = mutableMapOf<RelativePath, ByteArray>()
    val outside = mutableMapOf<String, ByteArray>()
    val gate = Gate()
    var listingFails = false
    var copied: CompletableDeferred<Unit>? = null

    /** Every file read, in order, so a test can tell a picture decoded again from one kept. */
    val reads = mutableListOf<RelativePath>()

    override suspend fun files(vaultPath: String): Outcome<List<RelativePath>, NotesError> {
        gate.pass()

        return if (listingFails) {
            Outcome.Failure(NotesError.OperationFailed(vaultPath))
        } else {
            Outcome.Success(contents.keys.sortedBy { it.value })
        }
    }

    override suspend fun read(
        vaultPath: String,
        path: RelativePath
    ): Outcome<ByteArray, NotesError> {
        gate.pass()
        reads += path

        return contents[path]?.let { Outcome.Success(it) }
            ?: Outcome.Failure(NotesError.EntryMissing(path.value))
    }

    override suspend fun write(
        vaultPath: String,
        path: RelativePath,
        bytes: ByteArray
    ): Outcome<Unit, NotesError> {
        gate.pass()

        val isTaken = path in contents || path in fileOperations.existing

        if (isTaken) {
            return Outcome.Failure(NotesError.NameTaken(path.name))
        }

        contents[path] = bytes
        fileOperations.existing += path

        return Outcome.Success(Unit)
    }

    override suspend fun copy(
        vaultPath: String,
        absolutePath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> {
        copied?.await()

        val bytes = outside[absolutePath]
            ?: return Outcome.Failure(NotesError.EntryMissing(absolutePath))

        return write(vaultPath, path, bytes)
    }

    override fun pathInVault(
        vaultPath: String,
        absolutePath: String
    ): RelativePath? = absolutePath
        .takeIf { it.startsWith("$vaultPath/") }
        ?.let { RelativePath(it.removePrefix("$vaultPath/")) }
}
