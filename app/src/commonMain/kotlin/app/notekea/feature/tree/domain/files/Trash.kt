package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

interface Trash {
    suspend fun moveToTrash(vaultPath: String, path: RelativePath): Outcome<TrashLocation, NotesError>
}
