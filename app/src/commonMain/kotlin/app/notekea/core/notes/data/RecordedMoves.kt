package app.notekea.core.notes.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFileOperations

class RecordedMoves(
    private val operations: NoteFileOperations,
    private val removals: AppRemovals
) : NoteFileOperations by operations {
    override suspend fun move(
        vaultPath: String,
        from: RelativePath,
        to: RelativePath
    ): Outcome<Unit, NotesError> = removals.recording(vaultPath, from) { operations.move(vaultPath, from, to) }
}
