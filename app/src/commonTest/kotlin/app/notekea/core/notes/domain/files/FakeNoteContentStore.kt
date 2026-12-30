package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.yield

class FakeNoteContentStore : NoteContentStore {
    val texts = mutableMapOf<RelativePath, String>()
    val refused = mutableSetOf<RelativePath>()
    val unreadable = mutableSetOf<RelativePath>()
    var suspendsLikeDisk = false
    val reads = mutableListOf<RelativePath>()
    var onRead: () -> Unit = {}
    val staleReads = ArrayDeque<String>()
    var readGate: CompletableDeferred<Unit>? = null

    override suspend fun readText(vaultPath: String, path: RelativePath): Outcome<String, NotesError> {
        if (suspendsLikeDisk) yield()
        readGate?.await()
        reads += path
        onRead()

        if (path in unreadable) {
            return Outcome.Failure(NotesError.Unreadable(path.value))
        }

        val text = staleReads.removeFirstOrNull() ?: texts[path]

        return text?.let { Outcome.Success(it) }
            ?: Outcome.Failure(NotesError.EntryMissing(path.value))
    }

    override suspend fun read(vaultPath: String, path: RelativePath): String? = readText(vaultPath, path).valueOrNull()

    override suspend fun replace(
        vaultPath: String,
        path: RelativePath,
        expected: String,
        content: String
    ): Outcome<Unit, NotesError> = when (val held = readText(vaultPath, path)) {
        is Outcome.Failure -> {
            held
        }

        is Outcome.Success -> {
            val changed = NotesError.ChangedOnDisk(path.value)
            if (held.value == expected) write(vaultPath, path, content) else Outcome.Failure(changed)
        }
    }

    override suspend fun write(
        vaultPath: String,
        path: RelativePath,
        content: String
    ): Outcome<Unit, NotesError> {
        if (suspendsLikeDisk) yield()

        if (path in refused) {
            return Outcome.Failure(NotesError.OperationFailed(path.value))
        }

        texts[path] = content

        return Outcome.Success(Unit)
    }
}
