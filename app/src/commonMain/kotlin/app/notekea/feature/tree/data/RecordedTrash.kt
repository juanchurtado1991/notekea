package app.notekea.feature.tree.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.AppRemovals
import app.notekea.core.notes.domain.NotesError
import app.notekea.feature.tree.domain.files.Trash
import app.notekea.feature.tree.domain.files.TrashLocation

class RecordedTrash(private val trash: Trash, private val removals: AppRemovals) : Trash {
    override suspend fun moveToTrash(vaultPath: String, path: RelativePath): Outcome<TrashLocation, NotesError> =
        removals.recording(vaultPath, path) { trash.moveToTrash(vaultPath, path) }
}
