package app.notekea.core.notes.domain.text

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations

suspend fun createFilled(
    noteFileOperations: NoteFileOperations,
    noteContentStore: NoteContentStore,
    vaultPath: String,
    path: RelativePath,
    text: String
): Outcome<Unit, NotesError> {
    val created = noteFileOperations.createFile(vaultPath, path)
    if (created is Outcome.Failure || text.isEmpty()) return created
    return fillCreated(noteFileOperations, noteContentStore, vaultPath, path, text)
}

suspend fun fillCreated(
    noteFileOperations: NoteFileOperations,
    noteContentStore: NoteContentStore,
    vaultPath: String,
    path: RelativePath,
    text: String
): Outcome<Unit, NotesError> {
    val written = noteContentStore.write(vaultPath, path, text)
    if (written is Outcome.Failure) noteFileOperations.deleteEmptyFile(vaultPath, path)
    return written
}
