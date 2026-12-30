package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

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
