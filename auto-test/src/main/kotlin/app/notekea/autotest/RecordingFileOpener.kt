package app.notekea.autotest

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FileOpener

class RecordingFileOpener : FileOpener {
    val opened = mutableListOf<RelativePath>()

    override suspend fun open(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> {
        opened += path
        return Outcome.Success(Unit)
    }
}
