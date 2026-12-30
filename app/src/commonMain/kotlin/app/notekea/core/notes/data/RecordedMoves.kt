package app.notekea.core.notes.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFileOperations
import kotlinx.coroutines.withContext

class RecordedMoves(
    private val operations: NoteFileOperations,
    private val removals: AppRemovals,
    private val dispatchers: AppDispatchers
) : NoteFileOperations by operations {
    override suspend fun move(
        vaultPath: String,
        from: RelativePath,
        to: RelativePath
    ): Outcome<Unit, NotesError> {
        val moved = operations.move(vaultPath, from, to)
        if (moved is Outcome.Success) withContext(dispatchers.io) { removals.add(vaultPath, from) }
        return moved
    }
}
