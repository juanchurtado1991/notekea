package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/** Makes the note at [path] with [text]; a note the disk refused to fill is not left behind empty. */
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

/** [createFilled] for a note already made empty, whose text needed the name it got. */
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
