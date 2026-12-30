package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.NotesError

class RenameEntryUseCase(
    private val noteFileOperations: NoteFileOperations,
    private val validateFileName: ValidateFileNameUseCase
) {
    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        newName: String
    ): Outcome<RelativePath, NotesError> {
        val baseName = baseNameOf(path, newName)
        val target = targetOf(path, newName)
        val fileName = target.name

        return when {
            !validateFileName(baseName.trimEnd()) || !validateFileName(fileName) -> {
                Outcome.Failure(NotesError.InvalidName)
            }

            fileName.startsWith(HIDDEN_PREFIX) -> {
                Outcome.Failure(NotesError.HiddenName)
            }

            target == path -> {
                Outcome.Success(path)
            }

            else -> {
                moveTo(vaultPath, path, target)
            }
        }
    }

    private suspend fun moveTo(
        vaultPath: String,
        path: RelativePath,
        target: RelativePath
    ): Outcome<RelativePath, NotesError> = noteFileOperations
        .move(
            vaultPath = vaultPath,
            from = path,
            to = target
        ).map { target }

    companion object {
        private const val HIDDEN_PREFIX = "."

        fun targetOf(path: RelativePath, newName: String): RelativePath {
            val baseName = baseNameOf(path, newName)

            val fileName = if (path.isMarkdown) {
                baseName.trimEnd() + RelativePath.MARKDOWN_EXTENSION
            } else {
                baseName
            }

            return path.folder.child(fileName)
        }

        private fun baseNameOf(path: RelativePath, newName: String): String {
            val trimmed = newName.trim()
            if (!path.isMarkdown) return trimmed
            return RelativePath.withoutMarkdownExtension(trimmed)
        }
    }
}
