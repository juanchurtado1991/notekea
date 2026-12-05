package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns

/*
 * New entries take the first free name, numbered as Obsidian does: `Untitled`, `Untitled 1`, `Untitled 2`… A name
 * taken between the check and the creation (another app, a sync) moves on to the next one instead of failing. The
 * candidates are bounded, so a folder that reports every name as taken cannot loop forever.
 */

private const val MAX_CANDIDATES = 1_000

suspend fun createUnderFreeName(
    noteFileOperations: NoteFileOperations,
    vaultPath: String,
    folder: RelativePath,
    baseName: String,
    extension: String,
    createAt: suspend (RelativePath) -> Outcome<Unit, NotesError>
): Outcome<RelativePath, NotesError> {
    for (number in 0 until MAX_CANDIDATES) {
        val path = folder.child(
            name = candidateOf(baseName = baseName, extension = extension, number = number)
        )

        if (noteFileOperations.exists(vaultPath = vaultPath, path = path)) continue

        when (val created = createAt(path)) {
            is Outcome.Success -> return Outcome.Success(value = path)
            is Outcome.Failure -> if (created.error !is NotesError.NameTaken) return created
        }
    }

    return Outcome.Failure(error = NotesError.NameTaken(name = baseName + extension))
}

/** The first name free in [folder], without creating it: for a file that is written later, once it is confirmed. */
suspend fun freePathOf(
    noteFileOperations: NoteFileOperations,
    vaultPath: String,
    folder: RelativePath,
    baseName: String,
    extension: String
): RelativePath {
    val candidates = (0 until MAX_CANDIDATES).asSequence().map {
        folder.child(name = candidateOf(baseName = baseName, extension = extension, number = it))
    }

    return candidates.firstOrNull {
        !noteFileOperations.exists(vaultPath = vaultPath, path = it)
    }
        ?: folder.child(name = baseName + extension)
}

private fun candidateOf(baseName: String, extension: String, number: Int): String =
    if (number == 0) baseName + extension else baseName + StringPatterns.SPACE + number + extension
