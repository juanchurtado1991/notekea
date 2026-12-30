package app.notekea.core.notes.domain.text

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createUnderFreeName

class KeepUnsavedTextUseCase(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    suspend operator fun invoke(
        vaultPath: String,
        file: RelativePath,
        text: String
    ): Outcome<RelativePath, NotesError> {
        val name = file.name.substringBeforeLast(EXTENSION_MARK)
        val extension = file.name.removePrefix(name)

        return createUnderFreeName(
            noteFileOperations,
            vaultPath,
            file.folder,
            name + SUFFIX,
            extension
        ) { path ->
            createFilled(noteFileOperations, noteContentStore, vaultPath, path, text)
        }
    }

    private companion object {
        const val EXTENSION_MARK = '.'
        const val SUFFIX = " (unsaved)"
    }
}
