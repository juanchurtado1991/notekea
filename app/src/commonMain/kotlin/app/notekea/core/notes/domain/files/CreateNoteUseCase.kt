package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.properties.NewNoteDefaults

class CreateNoteUseCase(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore,
    private val defaults: NewNoteDefaults
) {
    suspend operator fun invoke(
        vaultPath: String,
        folder: RelativePath,
        baseName: String
    ): Outcome<RelativePath, NotesError> = createUnderFreeName(
        noteFileOperations,
        vaultPath,
        folder,
        baseName,
        RelativePath.MARKDOWN_EXTENSION
    ) { path ->
        val created = noteFileOperations.createFile(vaultPath, path)

        val header = if (created is Outcome.Success) defaults.header() else ""

        if (header.isNotEmpty()) {
            noteContentStore.write(vaultPath, path, header)
        }

        created
    }
}
