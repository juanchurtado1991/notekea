package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * Keeps [text], what could not be saved over the note or chart at [file], in a new one beside it, `Name (unsaved)`,
 * numbered if taken, so nothing done is lost.
 */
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
