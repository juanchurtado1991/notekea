package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

class MoveEntryUseCase(private val noteFileOperations: NoteFileOperations) {
    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        folder: RelativePath
    ): Outcome<RelativePath, NotesError> {
        val target = folder.child(path.name)

        return when {
            folder == path.folder -> {
                Outcome.Success(path)
            }

            TreeDrop.isIntoItself(path, folder) -> {
                Outcome.Failure(NotesError.InvalidName)
            }

            noteFileOperations.exists(vaultPath, target) -> {
                Outcome.Failure(NotesError.NameTaken(path.name))
            }

            else -> {
                noteFileOperations
                    .move(
                        vaultPath = vaultPath,
                        from = path,
                        to = target
                    ).map { target }
            }
        }
    }
}
