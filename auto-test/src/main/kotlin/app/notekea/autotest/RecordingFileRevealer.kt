package app.notekea.autotest

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FileRevealer

class RecordingFileRevealer : FileRevealer {
    val revealed = mutableListOf<RelativePath>()

    override suspend fun reveal(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> {
        revealed += path
        return Outcome.Success(Unit)
    }
}
