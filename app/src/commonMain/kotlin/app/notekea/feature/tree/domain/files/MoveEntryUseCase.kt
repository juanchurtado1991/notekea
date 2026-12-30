package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.feature.tree.domain.tree.TreeDrop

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
