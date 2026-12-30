package app.notekea.feature.tree.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.NotesError
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.tree.domain.files.TrashLocation
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath

/** moveToSystemTrash takes an absolute path and returns whether the entry is now in the system trash. */
class SystemFirstTrash(
    private val moveToSystemTrash: (String) -> Boolean,
    private val fileSystem: FileSystem,
    private val vaultTrash: Trash,
    private val dispatchers: AppDispatchers,
    private val locks: NoteLocks
) : Trash {
    override suspend fun moveToTrash(vaultPath: String, path: RelativePath): Outcome<TrashLocation, NotesError> {
        val entry = vaultPath.toPath() / path.value

        val metadata = withContext(dispatchers.io) { fileSystem.metadataOrNull(entry) }

        // A system that answers too late still moved it: an entry that is gone is in its trash.
        val isInSystemTrash = apart(path, metadata?.isRegularFile == true) {
            withContext(dispatchers.io) {
                moveToSystemTrash(entry.toString()) || (metadata != null && !fileSystem.exists(entry))
            }
        }

        return if (isInSystemTrash) {
            Outcome.Success(TrashLocation.SYSTEM_TRASH)
        } else {
            vaultTrash.moveToTrash(vaultPath, path)
        }
    }

    // The system trash may take seconds: only moving a folder blocks all writes.
    private suspend fun apart(path: RelativePath, isFile: Boolean, move: suspend () -> Boolean): Boolean =
        if (isFile) locks.writing(path, move) else locks.moving(move)
}
