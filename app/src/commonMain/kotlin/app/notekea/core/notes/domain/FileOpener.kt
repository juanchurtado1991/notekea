package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

interface FileOpener {
    suspend fun open(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError>
}
