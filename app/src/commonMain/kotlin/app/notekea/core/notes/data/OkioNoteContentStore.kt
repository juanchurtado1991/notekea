package app.notekea.core.notes.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileAttributes
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path

/**
 * A write replaces the note atomically, keeping its [attributes]; on failure the note is left as it was ([writeWhole]).
 */
class OkioNoteContentStore(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers,
    private val attributes: NoteFileAttributes
) : NoteContentStore {
    // One file's writes go one at a time; a few locks shared by every path, whatever case it is written in.
    private val locks = List(LOCKS) { Mutex() }

    override suspend fun readText(
        vaultPath: String,
        path: RelativePath
    ): Outcome<String, NotesError> = withContext(dispatchers.io) {
        val file = fileOf(vaultPath, path)

        try {
            val bytes = fileSystem.read(file) { readByteArray() }
            Outcome.Success(bytes.decodeToString(throwOnInvalidSequence = true))
        } catch (_: IOException) {
            Outcome.Failure(
                fileSystem.readFailureOf(file, path)
            )
        } catch (_: CharacterCodingException) {
            Outcome.Failure(NotesError.Unreadable(path.value))
        }
    }

    override suspend fun read(
        vaultPath: String,
        path: RelativePath
    ): String? = readText(vaultPath, path).valueOrNull()

    override suspend fun replace(
        vaultPath: String,
        path: RelativePath,
        expected: String,
        content: String
    ): Outcome<Unit, NotesError> = lockOf(path).withLock {
        when (val held = readText(vaultPath, path)) {
            is Outcome.Failure -> {
                held
            }

            is Outcome.Success -> {
                val isChanged = held.value != expected
                val changed = NotesError.ChangedOnDisk(path.value)
                if (isChanged) Outcome.Failure(changed) else writeNow(vaultPath, path, content)
            }
        }
    }

    override suspend fun write(
        vaultPath: String,
        path: RelativePath,
        content: String
    ): Outcome<Unit, NotesError> = lockOf(path).withLock { writeNow(vaultPath, path, content) }

    private suspend fun writeNow(
        vaultPath: String,
        path: RelativePath,
        content: String
    ): Outcome<Unit, NotesError> = withContext(dispatchers.io) {
        val file = fileOf(vaultPath, path)

        try {
            fileSystem.writeWhole(
                file,
                content,
                { temporary ->
                    attributes.copy(
                        file.toString(),
                        temporary.toString()
                    )
                }
            )

            Outcome.Success(Unit)
        } catch (_: IOException) {
            Outcome.Failure(NotesError.OperationFailed(path.value))
        }
    }

    private fun lockOf(path: RelativePath): Mutex = locks[
        path.value
            .lowercase()
            .hashCode()
            .mod(LOCKS)
    ]

    private fun fileOf(
        vaultPath: String,
        path: RelativePath
    ): Path = fileSystem.inVault(vaultPath, path)

    private companion object {
        const val LOCKS = 64
    }
}
