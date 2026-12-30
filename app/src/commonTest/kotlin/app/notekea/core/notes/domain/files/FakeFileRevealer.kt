package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError

class FakeFileRevealer(var outcome: Outcome<Unit, NotesError> = Outcome.Success(Unit)) : FileRevealer {
    val revealed = mutableListOf<RelativePath>()

    override suspend fun reveal(vaultPath: String, path: RelativePath): Outcome<Unit, NotesError> {
        revealed += path
        return outcome
    }
}
