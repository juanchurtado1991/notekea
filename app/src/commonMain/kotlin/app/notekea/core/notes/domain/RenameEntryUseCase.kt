package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase

/**
 * Renames a note or folder in place and returns its new path. Notes are named without their extension, as the tree
 * shows them; a typed `.md` is not doubled. The name is trimmed and must be valid on every system and not start with
 * a dot, which would hide it. Keeping the current name changes nothing.
 */
class RenameEntryUseCase(
    private val noteFileOperations: NoteFileOperations,
    private val validateFileName: ValidateFileNameUseCase
) {
    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        newName: String
    ): Outcome<RelativePath, NotesError> {
        val baseName = baseNameOf(path = path, newName = newName)
        val target = targetOf(path = path, newName = newName)
        val fileName = target.name

        return when {
            !validateFileName(name = baseName.trimEnd()) || !validateFileName(name = fileName) -> {
                Outcome.Failure(error = NotesError.InvalidName)
            }

            fileName.startsWith(prefix = HIDDEN_PREFIX) -> {
                Outcome.Failure(
                    error = NotesError.HiddenName
                )
            }

            target == path -> {
                Outcome.Success(value = path)
            }

            else -> {
                moveTo(vaultPath = vaultPath, path = path, target = target)
            }
        }
    }

    private suspend fun moveTo(
        vaultPath: String,
        path: RelativePath,
        target: RelativePath
    ): Outcome<RelativePath, NotesError> = noteFileOperations.move(
        vaultPath = vaultPath,
        from = path,
        to = target
    ).map { target }

    companion object {
        private const val HIDDEN_PREFIX = "."

        /** Where [path] renamed to [newName] goes: in its folder, a note's `.md` added once. */
        fun targetOf(path: RelativePath, newName: String): RelativePath {
            val baseName = baseNameOf(path = path, newName = newName)

            val fileName = if (path.isMarkdown) {
                baseName.trimEnd() + RelativePath.MARKDOWN_EXTENSION
            } else {
                baseName
            }

            return path.folder.child(name = fileName)
        }

        private fun baseNameOf(path: RelativePath, newName: String): String {
            val trimmed = newName.trim()
            if (!path.isMarkdown) return trimmed
            return trimmed.removeSuffixIgnoringCase(suffix = RelativePath.MARKDOWN_EXTENSION)
        }

        private fun String.removeSuffixIgnoringCase(suffix: String): String {
            val hasSuffix = endsWith(suffix = suffix, ignoreCase = true)
            return if (hasSuffix) dropLast(n = suffix.length) else this
        }
    }
}
