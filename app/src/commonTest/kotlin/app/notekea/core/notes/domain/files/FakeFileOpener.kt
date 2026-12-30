package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

class FakeFileOpener : FileOpener {
    val opened = mutableListOf<RelativePath>()
    var failure: NotesError? = null

    override suspend fun open(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> {
        failure?.let {
            return Outcome.Failure(it)
        }

        opened += path

        return Outcome.Success(Unit)
    }
}
