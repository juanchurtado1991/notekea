package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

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
