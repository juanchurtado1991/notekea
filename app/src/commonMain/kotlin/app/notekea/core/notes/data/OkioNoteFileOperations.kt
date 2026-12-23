package app.notekea.core.notes.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf
import kotlinx.coroutines.withContext
import okio.FileMetadata
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/**
 * Creation uses `mustCreate` so nothing is truncated, moves are atomic, and a path leaving the vault changes nothing.
 * Where the disk tells no case or accent form apart, a rename that changes only that finds the same file, not a name
 * in use.
 */
class OkioNoteFileOperations(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers,
    private val locks: NoteLocks
) : NoteFileOperations {
    override suspend fun createFile(
        vaultPath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> = createIfFree(vaultPath, path) {
        fileSystem.write(it, true) {}
    }

    override suspend fun deleteEmptyFile(
        vaultPath: String,
        path: RelativePath
    ) = locks.writing(path) {
        withContext(dispatchers.io) {
            val file = resolve(vaultPath, path)

            try {
                if (fileSystem.metadataOrNull(path = file)?.size == 0L) fileSystem.delete(file)
            } catch (_: IOException) {
                // An empty file left behind holds nothing to lose.
            }
        }
    }

    // The disk itself refuses to delete a folder that holds anything, hidden files included.
    override suspend fun deleteEmptyFolder(
        vaultPath: String,
        path: RelativePath
    ): Boolean = withContext(dispatchers.io) {
        val folder = resolve(vaultPath, path)
        if (isFolder(folder)) attempt(path) { fileSystem.delete(folder) }
        !existsOnDisk(folder)
    }

    override suspend fun createFolder(
        vaultPath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> = createIfFree(vaultPath, path) {
        fileSystem.createDirectory(it, true)
    }

    override suspend fun exists(
        vaultPath: String,
        path: RelativePath
    ): Boolean = withContext(dispatchers.io) {
        existsOnDisk(
            resolve(vaultPath, path)
        )
    }

    override suspend fun placeOf(vaultPath: String, path: RelativePath): RelativePath = withContext(dispatchers.io) {
        fileSystem.placeInVault(vaultPath, path)
    }

    override suspend fun move(
        vaultPath: String,
        from: RelativePath,
        to: RelativePath
    ): Outcome<Unit, NotesError> = locks.moving {
        withContext(dispatchers.io) { moveNow(vaultPath, from, to) }
    }

    private fun moveNow(
        vaultPath: String,
        from: RelativePath,
        to: RelativePath
    ): Outcome<Unit, NotesError> {
        val source = resolve(vaultPath, from)

        val target = fileSystem.renamedInVault(vaultPath, to)

        val isSameName = nameKeyOf(from.value) == nameKeyOf(to.value)

        val isInVault = isInVault(vaultPath, target)

        return when {
            !isInVault -> {
                Outcome.Failure(NotesError.InvalidName)
            }

            !existsOnDisk(source) -> {
                Outcome.Failure(
                    NotesError.EntryMissing(from.value)
                )
            }

            existsOnDisk(target) && (!isSameName || isListed(target)) -> {
                Outcome.Failure(NotesError.NameTaken(to.name))
            }

            else -> {
                attempt(from) { fileSystem.atomicMove(source, target) }
            }
        }
    }

    private fun attempt(path: RelativePath, change: () -> Unit): Outcome<Unit, NotesError> = try {
        change()
        Outcome.Success(Unit)
    } catch (_: IOException) {
        Outcome.Failure(NotesError.OperationFailed(path.value))
    }

    // Never while an entry moves: its free place, taken after it was looked at, would be written over.
    private suspend fun createIfFree(
        vaultPath: String,
        path: RelativePath,
        create: (Path) -> Unit
    ): Outcome<Unit, NotesError> = locks.writing(path) {
        withContext(dispatchers.io) { createNow(vaultPath, path, create) }
    }

    private fun createNow(
        vaultPath: String,
        path: RelativePath,
        create: (Path) -> Unit
    ): Outcome<Unit, NotesError> {
        val target = resolve(vaultPath, path)

        val parent = path.folder

        return when {
            !isInVault(vaultPath, target) -> {
                Outcome.Failure(NotesError.InvalidName)
            }

            existsOnDisk(target) -> {
                Outcome.Failure(NotesError.NameTaken(path.name))
            }

            !isFolder(resolve(vaultPath, parent)) -> {
                Outcome.Failure(NotesError.EntryMissing(parent.value))
            }

            else -> {
                attempt(path) { create(target) }
            }
        }
    }

    /** Whether [file], once its `..` are followed (Okio takes `\\` for a separator too), is inside the vault. */
    private fun isInVault(vaultPath: String, file: Path): Boolean {
        val vault = vaultPath.toPath(true)
        val normalized = file.normalized()

        return normalized.root == vault.root &&
            normalized.segments.take(n = vault.segments.size) == vault.segments
    }

    /**
     * Whether [file]'s folder lists it by that exact name; a case-insensitive disk finds `Foo.md` when only `foo.md`
     * exists.
     */
    private fun isListed(file: Path): Boolean = file
        .parent
        ?.let { fileSystem.listOrNull(it) }
        .orEmpty()
        .any { it.name == file.name }

    private fun existsOnDisk(file: Path): Boolean = metadataOrNull(file = file) != null

    private fun isFolder(file: Path): Boolean = metadataOrNull(file = file)?.isDirectory == true

    private fun metadataOrNull(file: Path): FileMetadata? = try {
        fileSystem.metadataOrNull(file)
    } catch (_: IOException) {
        null
    }

    private fun resolve(
        vaultPath: String,
        path: RelativePath
    ): Path = fileSystem.inVault(vaultPath, path)
}
