package app.notekea.feature.tree.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.AppRemovals
import app.notekea.core.notes.domain.NotesError
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.tree.domain.files.TrashLocation
import kotlinx.coroutines.withContext

class RecordedTrash(
    private val trash: Trash,
    private val removals: AppRemovals,
    private val dispatchers: AppDispatchers
) : Trash {
    override suspend fun moveToTrash(vaultPath: String, path: RelativePath): Outcome<TrashLocation, NotesError> {
        val trashed = trash.moveToTrash(vaultPath, path)
        if (trashed is Outcome.Success) withContext(dispatchers.io) { removals.add(vaultPath, path) }
        return trashed
    }
}
