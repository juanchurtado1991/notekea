package app.notekea.feature.tree.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.StringPatterns
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.VaultTrash
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.tree.domain.files.TrashLocation
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/** The vault's .trash folder is the one Obsidian uses. */
class VaultFolderTrash(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers,
    private val locks: NoteLocks
) : Trash {
    override suspend fun moveToTrash(
        vaultPath: String,
        path: RelativePath
    ): Outcome<TrashLocation, NotesError> = locks.moving {
        withContext(dispatchers.io) { moveNow(vaultPath, path) }
    }

    private fun moveNow(vaultPath: String, path: RelativePath): Outcome<TrashLocation, NotesError> {
        val source = vaultPath.toPath() / path.value

        if (fileSystem.metadataOrNull(path = source) == null) {
            return Outcome.Failure(NotesError.EntryMissing(path.value))
        }

        return try {
            val target = freeTarget(vaultPath, path)
            target.parent?.let { fileSystem.createDirectories(it) }
            fileSystem.atomicMove(source, target)

            Outcome.Success(TrashLocation.VAULT_TRASH_FOLDER)
        } catch (_: IOException) {
            Outcome.Failure(NotesError.OperationFailed(path.value))
        }
    }

    /** Free only while the caller holds [NoteLocks.moving]. */
    fun freeTarget(vaultPath: String, path: RelativePath): Path {
        val trashFolder = vaultPath.toPath() / VaultTrash.NAME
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
        private const val FIRST_SUFFIX = 1
    }
}
