package app.notekea.core.notes.data

import app.notekea.core.platform.data.writeWhole
import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileAttributes
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath

/** Replaces the note atomically, keeping its attributes; on failure it is unchanged. */
class OkioNoteContentStore(
    private val fileSystem: FileSystem,
    private val dispatchers: AppDispatchers,
    private val attributes: NoteFileAttributes,
    private val locks: NoteLocks
) : NoteContentStore {
    override suspend fun readText(
        vaultPath: String,
        path: RelativePath
    ): Outcome<String, NotesError> = withContext(dispatchers.io) {
        val file = fileOf(vaultPath, path)

        try {
            val bytes = fileSystem.read(file) { readByteArray() }
            Outcome.Success(bytes.decodeToString(throwOnInvalidSequence = true))
        } catch (_: IOException) {
            Outcome.Failure(fileSystem.readFailureOf(file, path))
        } catch (_: CharacterCodingException) {
            Outcome.Failure(NotesError.Unreadable(path.value))
        }
    }

    override suspend fun read(vaultPath: String, path: RelativePath): String? = readText(vaultPath, path).valueOrNull()

    override suspend fun replace(
        vaultPath: String,
        path: RelativePath,
        expected: String,
        content: String
    ): Outcome<Unit, NotesError> = locks.writing(path) {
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
    ): Outcome<Unit, NotesError> = locks.writing(path) { writeNow(vaultPath, path, content) }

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
                    attributes.copy(file.toString(), temporary.toString())
                }
            )

            Outcome.Success(Unit)
        } catch (_: IOException) {
            Outcome.Failure(NotesError.OperationFailed(path.value))
        }
    }

    // Exact name: if "Ideas.md" is gone, never read or overwrite "ideas.md".
    private fun fileOf(vaultPath: String, path: RelativePath): Path = vaultPath.toPath() / path.value
}
