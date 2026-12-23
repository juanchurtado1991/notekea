package app.notekea.tree.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.Trash
import app.notekea.tree.domain.TrashLocation
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/**
 * [Trash] in the vault's own `.trash` folder, the same place Obsidian uses, so it works on every system and the vault
 * tree already hides it. Entries keep their name; when it is in use, a number is added (`Arepas 2.md`).
 */
class VaultFolderTrash(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers,
    private val locks: NoteLocks = NoteLocks()
) : Trash {
    override suspend fun moveToTrash(
        vaultPath: String,
        path: RelativePath
    ): Outcome<TrashLocation, NotesError> = locks.moving {
        withContext(dispatchers.io) { moveNow(vaultPath, path) }
    }

    private fun moveNow(
        vaultPath: String,
        path: RelativePath
    ): Outcome<TrashLocation, NotesError> {
        val source = vaultPath.toPath() / path.value

        if (fileSystem.metadataOrNull(path = source) == null) {
            return Outcome.Failure(NotesError.EntryMissing(path.value))
        }

        return try {
            val trashFolder = vaultPath.toPath() / TRASH_FOLDER
            fileSystem.createDirectories(trashFolder)

            fileSystem.atomicMove(
                source,
                freeTarget(trashFolder, path)
            )

            Outcome.Success(TrashLocation.VAULT_TRASH_FOLDER)
        } catch (_: IOException) {
            Outcome.Failure(NotesError.OperationFailed(path.value))
        }
    }

    private fun freeTarget(trashFolder: Path, path: RelativePath): Path {
        val extension = path.name.removePrefix(path.nameWithoutExtension)

        return generateSequence(seed = FIRST_SUFFIX) {
            it + 1
        }.map { number ->
            val name = if (number == FIRST_SUFFIX) {
                path.name
            } else {
                path.nameWithoutExtension + StringPatterns.SPACE + number + extension
            }

            trashFolder / name
        }.first {
            fileSystem.metadataOrNull(path = it) == null
        }
    }

    companion object {
        const val TRASH_FOLDER = ".trash"
        private const val FIRST_SUFFIX = 1
    }
}
