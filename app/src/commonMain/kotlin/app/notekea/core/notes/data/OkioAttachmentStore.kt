package app.notekea.core.notes.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.platform.data.writeWhole
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.attachments.AttachmentStore
import kotlinx.coroutines.withContext
import okio.BufferedSink
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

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
            Outcome.Failure(fileSystem.readFailureOf(file, path))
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

    private suspend fun create(
        vaultPath: String,
        path: RelativePath,
        writeFile: (BufferedSink) -> Unit
    ): Outcome<Unit, NotesError> = withContext(dispatchers.io) {
        val target = resolve(vaultPath, path)

        // The empty file takes the name, which another writer can no longer take, until the whole one replaces it. Only
        // a file this call created is removed on failure: one that appeared meanwhile is another writer's.
        var isCreated = false

        try {
            if (fileSystem.exists(target)) {
                return@withContext Outcome.Failure(NotesError.NameTaken(path.name))
            }

            target.parent?.let { fileSystem.createDirectories(it) }

            fileSystem.write(target, true) { isCreated = true }
            fileSystem.writeWhole(target, write = writeFile)

            Outcome.Success(Unit)
        } catch (_: IOException) {
            if (isCreated) removeEmpty(target)
            Outcome.Failure(NotesError.OperationFailed(path.value))
        }
    }

    private fun removeEmpty(target: Path) {
        try {
            fileSystem.delete(target, false)
        } catch (_: IOException) {
            // Could not be written nor removed; the caller reports the failure.
        }
    }

    private fun resolve(vaultPath: String, path: RelativePath): Path = fileSystem.inVault(vaultPath, path)
}
