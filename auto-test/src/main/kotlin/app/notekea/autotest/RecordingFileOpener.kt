package app.notekea.autotest

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FileOpener
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

class RecordingFileOpener : FileOpener {
    val opened = mutableListOf<RelativePath>()

    override suspend fun open(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> {
        opened += path
        return Outcome.Success(Unit)
    }
}
