package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * Files and folders as a set of paths. [failure] makes every change fail; [takenOnCreate] simulates names taken by
 * another app between the check and the creation; [onMove] lets what a test holds about the files follow a move. Every
 * call goes through [gate], as the disk takes its time.
 */
class FakeNoteFileOperations : NoteFileOperations {
    val existing = mutableSetOf<RelativePath>()
    val moves = mutableListOf<Pair<RelativePath, RelativePath>>()
    val takenOnCreate = mutableSetOf<RelativePath>()
    var failure: NotesError? = null
    val gate = Gate()
    var onMove: (RelativePath, RelativePath) -> Unit = { _, _ -> }

    /** Holds a move alone, while the other calls go on. */
    var beforeMove: suspend () -> Unit = {}

    override suspend fun createFile(
        vaultPath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> = create(path)

    override suspend fun deleteEmptyFile(vaultPath: String, path: RelativePath) {
        gate.pass()
        existing -= path
    }

    override suspend fun deleteEmptyFolder(vaultPath: String, path: RelativePath): Boolean {
        gate.pass()
        if (existing.any { it != path && it.isWithin(path) }) return false
        existing -= path
        return true
    }

    override suspend fun createFolder(
        vaultPath: String,
        path: RelativePath
    ): Outcome<Unit, NotesError> = create(path)

    override suspend fun exists(vaultPath: String, path: RelativePath): Boolean {
        gate.pass()
        return existing.any { nameKeyOf(it.value) == nameKeyOf(path.value) }
    }

    override suspend fun placeOf(vaultPath: String, path: RelativePath): RelativePath {
        gate.pass()
        val places = existing.flatMap { listOf(it) + it.ancestors }.toSet()

        return path.value
            .split(
                RelativePath.SEPARATOR
            ).filter { it.isNotEmpty() }
            .fold(RelativePath.ROOT) { place, name ->
                val given = place.child(name)
                if (given in
                    places
                ) {
                    given
                } else {
                    places.firstOrNull { nameKeyOf(it.value) == nameKeyOf(given.value) } ?: given
                }
            }
    }

    override suspend fun move(
        vaultPath: String,
        from: RelativePath,
        to: RelativePath
    ): Outcome<Unit, NotesError> {
        gate.pass()
        beforeMove()

        failure?.let {
            return Outcome.Failure(it)
        }

        moves += from to to
        existing -= from
        existing += to
        onMove(from, to)

        return Outcome.Success(Unit)
    }

    private suspend fun create(path: RelativePath): Outcome<Unit, NotesError> {
        gate.pass()

        failure?.let {
            return Outcome.Failure(it)
        }

        if (path in takenOnCreate) {
            return Outcome.Failure(NotesError.NameTaken(path.name))
        }

        existing += path

        return Outcome.Success(Unit)
    }
}
