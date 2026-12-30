package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createUnderFreeName
import app.notekea.core.notes.domain.text.createFilled

class DuplicateNoteUseCase(
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore
) {
    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath,
        suffix: String
    ): Outcome<RelativePath, NotesError> {
        val text = noteContentStore.read(vaultPath, note) ?: return Outcome.Failure(NotesError.EntryMissing(note.value))

        return createUnderFreeName(
            noteFileOperations,
            vaultPath,
            note.folder,
            "${note.nameWithoutExtension} $suffix",
            RelativePath.MARKDOWN_EXTENSION
        ) { path ->
            createFilled(noteFileOperations, noteContentStore, vaultPath, path, text)
        }
    }
}
