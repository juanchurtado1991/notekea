package app.notekea.core.notes.domain.attachments

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.Gate
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import kotlinx.coroutines.CompletableDeferred

class FakeAttachmentStore(
    private val fileOperations: FakeNoteFileOperations = FakeNoteFileOperations()
) : AttachmentStore {
    val contents = mutableMapOf<RelativePath, ByteArray>()
    val outside = mutableMapOf<String, ByteArray>()
    val gate = Gate()
    var copied: CompletableDeferred<Unit>? = null

    val unreadable = mutableSetOf<RelativePath>()
    var failure: Throwable? = null

    val reads = mutableListOf<RelativePath>()

    override suspend fun read(vaultPath: String, path: RelativePath): Outcome<ByteArray, NotesError> {
        gate.pass()
        reads += path
        failure?.let { throw it }
        if (path in unreadable) return Outcome.Failure(NotesError.OperationFailed(path.value))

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

    override fun pathInVault(vaultPath: String, absolutePath: String): RelativePath? = absolutePath
        .takeIf { it.startsWith("$vaultPath/") }
        ?.let { RelativePath(it.removePrefix("$vaultPath/")) }
}
