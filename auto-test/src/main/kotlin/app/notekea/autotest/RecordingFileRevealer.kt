package app.notekea.autotest

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.FileRevealer
import java.util.concurrent.CopyOnWriteArrayList

/** The app adds to it on its threads while the case reads it on its own. */
class RecordingFileRevealer : FileRevealer {
    val revealed = CopyOnWriteArrayList<RelativePath>()

    override suspend fun reveal(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> {
        revealed += path
        return Outcome.Success(Unit)
    }
}
