package app.notekea.tree.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.data.NoteLocks
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.Trash
import app.notekea.tree.domain.TrashLocation
import kotlinx.coroutines.withContext
import okio.Path.Companion.toPath

/**
 * [Trash] that prefers the operating system's trash, where users look first, and falls back to [vaultTrash] when the
 * system trash is not available or refuses the entry (a vault on another disk, a desktop without a trash service).
 * [moveToSystemTrash] takes an absolute path and returns whether the entry is now in the system trash.
 */
class SystemFirstTrash(
    private val moveToSystemTrash: (String) -> Boolean,
    private val vaultTrash: Trash,
    private val dispatchers: AppDispatchers,
    private val locks: NoteLocks = NoteLocks()
) : Trash {
    override suspend fun moveToTrash(
        vaultPath: String,
        path: RelativePath
    ): Outcome<TrashLocation, NotesError> {
        val absolutePath = (vaultPath.toPath() / path.value).toString()

        val isInSystemTrash = locks.moving {
            withContext(dispatchers.io) { moveToSystemTrash(absolutePath) }
        }

        return if (isInSystemTrash) {
            Outcome.Success(TrashLocation.SYSTEM_TRASH)
        } else {
            vaultTrash.moveToTrash(vaultPath, path)
        }
    }
}
