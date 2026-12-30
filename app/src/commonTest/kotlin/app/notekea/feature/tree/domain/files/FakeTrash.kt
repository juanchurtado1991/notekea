package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.Gate
import app.notekea.core.notes.domain.NotesError

class FakeTrash(var outcome: Outcome<TrashLocation, NotesError> = Outcome.Success(TrashLocation.VAULT_TRASH_FOLDER)) :
    Trash {
    val trashed = mutableListOf<RelativePath>()
    val refused = mutableSetOf<RelativePath>()
    val gate = Gate()

    override suspend fun moveToTrash(vaultPath: String, path: RelativePath): Outcome<TrashLocation, NotesError> {
        gate.pass()
        if (path in refused) return Outcome.Failure(NotesError.EntryMissing(path.value))
        trashed += path
        return outcome
    }
}
