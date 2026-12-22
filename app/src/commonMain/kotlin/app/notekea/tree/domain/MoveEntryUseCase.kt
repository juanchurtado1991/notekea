package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

/**
 * Moves a note, a file or a folder into `folder` under its own name, as dragging it there in the tree does, and
 * returns its new path. Nothing moves into where it already is; a folder never moves into itself, and a name taken
 * there is said, never written over.
 */
class MoveEntryUseCase(private val noteFileOperations: NoteFileOperations) {
    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        folder: RelativePath
    ): Outcome<RelativePath, NotesError> {
        val target = folder.child(path.name)
        val isInside = folder == path || (!folder.isRoot && folder.isWithin(path))

        return when {
            folder == path.folder -> {
                Outcome.Success(path)
            }

            isInside -> {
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
