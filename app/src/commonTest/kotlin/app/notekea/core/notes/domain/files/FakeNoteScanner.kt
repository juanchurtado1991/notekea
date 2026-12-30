package app.notekea.core.notes.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import kotlinx.coroutines.CompletableDeferred

class FakeNoteScanner(private val stored: () -> Set<RelativePath> = { emptySet() }) : NoteScanner {
    val files = mutableMapOf<RelativePath, NoteFile>()
    val folders = mutableSetOf<RelativePath>()
    val attachments = mutableMapOf<RelativePath, NoteFile>()
    var failure: NotesError? = null
    var scanCount = 0
    var scanGate: CompletableDeferred<Unit>? = null

    fun addNote(file: NoteFile) {
        files[file.path] = file
        folders += generateSequence(seed = file.path.parent) { it.parent }.filterNot { it.isRoot }
    }

    fun addAttachment(file: NoteFile) {
        attachments[file.path] = file
        folders += generateSequence(seed = file.path.parent) { it.parent }.filterNot { it.isRoot }
    }

    override suspend fun scan(vaultPath: String): Outcome<VaultListing, NotesError> {
        scanCount++
        scanGate?.await()

        failure?.let { return Outcome.Failure(it) }

        val (notes, others) = (stored() - files.keys - attachments.keys)
            .map { NoteFile(it, null, null) }
            .partition { it.path.isMarkdown }

        return Outcome.Success(
            VaultListing(
                folders.toSet(),
                files.values + notes,
                attachments.values + others
            )
        )
    }

    override suspend fun stat(vaultPath: String, path: RelativePath): NoteFile? = files[path] ?: attachments[path]
}
