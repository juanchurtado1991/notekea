package app.notekea.feature.settings.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

fun interface NoteTrash {
    suspend fun moveToTrash(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError>
}
