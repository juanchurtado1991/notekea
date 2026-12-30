package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

interface Trash {
    suspend fun moveToTrash(vaultPath: String, path: RelativePath): Outcome<TrashLocation, NotesError>
}
