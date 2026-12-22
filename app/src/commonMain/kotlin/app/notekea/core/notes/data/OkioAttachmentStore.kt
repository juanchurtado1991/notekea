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

/**
 * [AttachmentStore] on Okio. New files are written with `mustCreate`, so a file that appears meanwhile is never
 * overwritten; their folders are created first. Listing skips hidden folders and files, as the vault tree does.
 */
class OkioAttachmentStore(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers
) : AttachmentStore {
    override suspend fun files(vaultPath: String): Outcome<List<RelativePath>, NotesError> = withContext(
        dispatchers.io
    ) {
        val root = vaultPath.toPath()

        try {
            // Listing a folder that is gone gives no files and no error, which is not an empty vault.
            if (!fileSystem.exists(root)) {
                return@withContext Outcome.Failure(
                    NotesError.VaultMissing(vaultPath)
                )
            }

            val files = fileSystem
                .listRecursively(dir = root)
                .map {
                    RelativePath(
                        it
                            .relativeTo(other = root)
                            .segments
                            .joinToString(RelativePath.SEPARATOR)
                    )
                }.filterNot { it.isHidden }
                .filter {
                    fileSystem.metadataOrNull(path = root / it.value)?.isRegularFile == true
                }.toList()

            Outcome.Success(files)
        } catch (_: IOException) {
            Outcome.Failure(NotesError.OperationFailed(vaultPath))
        }
    }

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

    override suspend fun folders(vaultPath: String): List<RelativePath> = withContext(dispatchers.io) {
        val root = vaultPath.toPath()

        try {
            fileSystem
                .listRecursively(dir = root)
                .filter {
                    fileSystem.metadataOrNull(path = it)?.isDirectory == true
                }.map {
                    RelativePath(
                        it
                            .relativeTo(other = root)
                            .segments
                            .joinToString(RelativePath.SEPARATOR)
                    )
                }.filterNot { it.isHidden }
                .toList()
        } catch (_: IOException) {
            emptyList()
        }
    }

    override suspend fun copy(
        vaultPath: String,
        absolutePath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> = create(vaultPath, path) { sink ->
        fileSystem.read(absolutePath.toPath()) { sink.writeAll(this) }
    }

    override fun pathInVault(vaultPath: String, absolutePath: String): RelativePath? {
        val root = vaultPath.toPath().normalized()
        val file = absolutePath.toPath().normalized()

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

    override fun absolutePath(
        vaultPath: String,
        path: RelativePath
    ): String = resolve(vaultPath, path).toString()

    /** Creates [path]'s folders, then the file, written by [writeFile]; a path in use is [NotesError.NameTaken]. */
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

    /**
     * What was written before it failed is no file to keep: half a picture, and its name taken for good. This call
     * created [target], so nothing of the person's is removed.
     */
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
