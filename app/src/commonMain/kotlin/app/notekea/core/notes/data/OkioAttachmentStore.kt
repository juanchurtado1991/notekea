package app.notekea.core.notes.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.withContext
import okio.BufferedSink
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/** New files are written with `mustCreate`, so one that appears meanwhile is never overwritten. */
class OkioAttachmentStore(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers
) : AttachmentStore {
    override suspend fun read(
        vaultPath: String,
        path: RelativePath
    ): Outcome<ByteArray, NotesError> = withContext(dispatchers.io) {
        val file = resolve(vaultPath, path)

        try {
            Outcome.Success(fileSystem.read(file) { readByteArray() })
        } catch (_: IOException) {
            Outcome.Failure(
                fileSystem.readFailureOf(file, path)
            )
        }
    }

    override suspend fun write(
        vaultPath: String,
        path: RelativePath,
        bytes: ByteArray
    ): Outcome<Unit, NotesError> = create(vaultPath, path) { sink ->
        sink.write(bytes)
    }

    override suspend fun copy(
        vaultPath: String,
        absolutePath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> = create(vaultPath, path) { sink ->
        fileSystem.read(absolutePath.toPath()) { sink.writeAll(this) }
    }

    override fun pathInVault(vaultPath: String, absolutePath: String): RelativePath? {
        val root = vaultPath.toPath()
        val file = absolutePath.toPath()
        insideOf(root.normalized(), file.normalized())?.let { return it }

        val realRoot = realOf(root) ?: return null
        val realFile = realOf(file) ?: return null
        return insideOf(realRoot, realFile)
    }

    // Where the disk has it, whatever links lead there: a vault may be opened through one.
    private fun realOf(path: Path): Path? = try {
        fileSystem.canonicalize(path)
    } catch (_: IOException) {
        null
    }

    private fun insideOf(root: Path, file: Path): RelativePath? {
        // Compared by segments: `/home/me/notes-old` starts like `/home/me/notes` but is not inside it.
        val isInside =
            file.root == root.root &&
                file.segments.size > root.segments.size &&
                file.segments.take(n = root.segments.size) == root.segments

        if (!isInside) return null

        return RelativePath(
            file
                .relativeTo(other = root)
                .segments
                .joinToString(RelativePath.SEPARATOR)
        )
    }

    /** Creates [path]'s folders, then the file; a path in use is [NotesError.NameTaken]. */
    private suspend fun create(
        vaultPath: String,
        path: RelativePath,
        writeFile: (BufferedSink) -> Unit
    ): Outcome<Unit, NotesError> = withContext(dispatchers.io) {
        val target = resolve(vaultPath, path)

        // Only a file this call created is removed on failure: one that appeared after the check above makes
        // `mustCreate` fail, and it is another writer's picture.
        var isCreated = false

        try {
            if (fileSystem.exists(target)) {
                return@withContext Outcome.Failure(NotesError.NameTaken(path.name))
            }

            target.parent?.let { fileSystem.createDirectories(it) }

            fileSystem.write(target, true) {
                isCreated = true
                writeFile(this)
            }

            Outcome.Success(Unit)
        } catch (_: IOException) {
            if (isCreated) removeHalfWritten(target)
            Outcome.Failure(NotesError.OperationFailed(path.value))
        }
    }

    /** This call created [target], so removing a half-written file removes nothing of the person's. */
    private fun removeHalfWritten(target: Path) {
        try {
            fileSystem.delete(target, false)
        } catch (_: IOException) {
            // It could not be written, nor removed: the failure the caller returns is what is told.
        }
    }

    private fun resolve(
        vaultPath: String,
        path: RelativePath
    ): Path = fileSystem.inVault(vaultPath, path)
}
