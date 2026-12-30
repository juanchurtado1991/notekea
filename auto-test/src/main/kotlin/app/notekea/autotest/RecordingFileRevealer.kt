package app.notekea.autotest

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FileRevealer
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

class RecordingFileRevealer : FileRevealer {
    val revealed = mutableListOf<RelativePath>()

    override suspend fun reveal(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> {
        revealed += path
        return Outcome.Success(Unit)
    }
}
