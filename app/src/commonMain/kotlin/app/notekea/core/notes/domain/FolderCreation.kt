package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/*
 * Folders made on the way to a new entry (a daily note in `Diary/2026/October`, the templates folder): each missing
 * one is created from the top down; one made meanwhile by another app is fine.
 */

/**
 * Creates [folder] and its missing parents, telling [onCreated] each one it made; a failure, or null when all exist.
 */
suspend fun createMissingFolders(
    noteFileOperations: NoteFileOperations,
    vaultPath: String,
    folder: RelativePath,
    onCreated: (RelativePath) -> Unit = {}
): Outcome.Failure<NotesError>? {
    val missing = (sequenceOf(folder).filterNot { it.isRoot } + folder.ancestors)
        .toList()
        .asReversed()
        .filterNot { noteFileOperations.exists(vaultPath, it) }

    missing.forEach { path ->
        when (val created = noteFileOperations.createFolder(vaultPath, path)) {
            is Outcome.Success -> onCreated(path)
            is Outcome.Failure -> if (created.error !is NotesError.NameTaken) return created
        }
    }

    return null
}
