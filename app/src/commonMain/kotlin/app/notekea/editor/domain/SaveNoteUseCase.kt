package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

/**
 * Writes the editor's [NoteDocument] back, never over a change made elsewhere: when the file no longer holds
 * `expectedOnDisk` nothing is written ([NotesError.ChangedOnDisk]); a missing file is not recreated, an unreadable one
 * not replaced. Null skips the check. Returns the text written.
 */
class SaveNoteUseCase(private val noteContentStore: NoteContentStore) {
    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        document: NoteDocument,
        expectedOnDisk: String?
    ): Outcome<String, NotesError> {
        val text = document.toText()

        val written = if (expectedOnDisk == null) {
            noteContentStore.write(vaultPath, path, text)
        } else {
            noteContentStore.replace(vaultPath, path, expectedOnDisk, text)
        }

        return written.map { text }
    }
}
