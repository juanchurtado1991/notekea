package app.notekea.tree.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.Trash
import app.notekea.tree.domain.TrashLocation
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * [Trash] that prefers the operating system's trash, where users look first, and falls back to [vaultTrash] when the
 * system trash is not available or refuses the entry (a vault on another disk, a desktop without a trash service).
 * [moveToSystemTrash] takes an absolute path and returns whether the entry is now in the system trash.
 */
class SystemFirstTrash(
    private val moveToSystemTrash: (String) -> Boolean,
    private val fileSystem: FileSystem,
    private val vaultTrash: Trash,
    private val dispatchers: AppDispatchers,
    private val locks: NoteLocks
) : Trash {
    override suspend fun moveToTrash(
        vaultPath: String,
        path: RelativePath
    ): Outcome<TrashLocation, NotesError> {
        val entry = vaultPath.toPath() / path.value

        val metadata = withContext(dispatchers.io) { fileSystem.metadataOrNull(entry) }

        // A system that answers too late has moved it all the same: an entry that is gone is in its trash.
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

    // The system may take seconds to answer: only a folder, which takes every note in it along, stops them all.
    private suspend fun apart(path: RelativePath, isFile: Boolean, move: suspend () -> Boolean): Boolean =
        if (isFile) locks.writing(path, move) else locks.moving(move)
}
