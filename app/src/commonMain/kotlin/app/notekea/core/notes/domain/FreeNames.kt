package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns

/*
 * New entries take the first free name, numbered as Obsidian does: `Untitled`, `Untitled 1`, `Untitled 2`…, in their
 * folder as the vault names it, so the path answered is the one its tree and its notes go by. A name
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
    val place = noteFileOperations.placeOf(vaultPath, folder)

    for (number in 0 until MAX_CANDIDATES) {
        val path = place.child(
            candidateOf(baseName, extension, number)
        )

        if (noteFileOperations.exists(vaultPath, path)) continue

        when (val created = createAt(path)) {
            is Outcome.Success -> return Outcome.Success(path)
            is Outcome.Failure -> if (created.error !is NotesError.NameTaken) return created
        }
    }

    return Outcome.Failure(NotesError.NameTaken(baseName + extension))
}

/** The first free name in [folder], without creating it. */
suspend fun freePathOf(
    noteFileOperations: NoteFileOperations,
    vaultPath: String,
    folder: RelativePath,
    baseName: String,
    extension: String
): RelativePath {
    val place = noteFileOperations.placeOf(vaultPath, folder)

    val candidates = (0 until MAX_CANDIDATES).asSequence().map {
        place.child(candidateOf(baseName, extension, it))
    }

    return candidates.firstOrNull {
        !noteFileOperations.exists(vaultPath, it)
    }
        ?: place.child(baseName + extension)
}

private fun candidateOf(baseName: String, extension: String, number: Int): String =
    if (number == 0) baseName + extension else baseName + StringPatterns.SPACE + number + extension
