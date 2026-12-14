package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * Creates a note in `folder` named after `baseName` (the localized "Untitled"), numbered when it is taken: empty but
 * for the properties every new note starts with ([defaults]).
 */
class CreateNoteUseCase(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore? = null,
    private val defaults: NewNoteDefaults? = null
) {
    suspend operator fun invoke(
        vaultPath: String,
        folder: RelativePath,
        baseName: String
    ): Outcome<RelativePath, NotesError> = createUnderFreeName(
        noteFileOperations = noteFileOperations,
        vaultPath = vaultPath,
        folder = folder,
        baseName = baseName,
        extension = RelativePath.MARKDOWN_EXTENSION
    ) { path ->
        val created = noteFileOperations.createFile(vaultPath = vaultPath, path = path)

        // Written after the file exists: a note without them is still a note, so a failure here is not the creation's.
        val header = if (created is Outcome.Success) defaults?.header().orEmpty() else ""

        if (header.isNotEmpty()) {
            noteContentStore?.write(vaultPath = vaultPath, path = path, content = header)
        }

        created
    }
}
