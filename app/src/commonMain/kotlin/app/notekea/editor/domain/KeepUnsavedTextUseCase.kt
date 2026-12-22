package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createUnderFreeName

/**
 * Keeps [text], the note's text that could not be saved over [note], in a new note beside it, `Name (unsaved)`,
 * numbered if taken, so nothing typed is lost.
 */
class KeepUnsavedTextUseCase(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath,
        text: String
    ): Outcome<RelativePath, NotesError> = createUnderFreeName(
        noteFileOperations,
        vaultPath,
        note.folder,
        note.nameWithoutExtension + SUFFIX,
        RelativePath.MARKDOWN_EXTENSION
    ) { path ->
        when (val created = noteFileOperations.createFile(vaultPath, path)) {
            is Outcome.Failure -> {
                created
            }

            is Outcome.Success -> {
                noteContentStore.write(vaultPath = vaultPath, path = path, content = text).also {
                    if (it is Outcome.Failure) {
                        noteFileOperations.deleteEmptyFile(vaultPath, path)
                    }
                }
            }
        }
    }

    private companion object {
        const val SUFFIX = " (unsaved)"
    }
}
