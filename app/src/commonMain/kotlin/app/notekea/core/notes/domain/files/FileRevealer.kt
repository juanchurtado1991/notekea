package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

interface FileRevealer {
    suspend fun reveal(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError>
}
