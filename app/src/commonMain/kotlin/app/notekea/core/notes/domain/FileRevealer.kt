package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

interface FileRevealer {
    suspend fun reveal(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError>
}
