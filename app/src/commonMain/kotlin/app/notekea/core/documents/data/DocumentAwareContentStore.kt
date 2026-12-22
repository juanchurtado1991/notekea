package app.notekea.core.documents.data

import app.notekea.core.documents.domain.DocumentFormat
import app.notekea.core.documents.domain.DocumentReader
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath

/**
 * The vault's text for its readers: a note as stored, a document as the Markdown read out of it. Documents are never
 * written.
 */
class DocumentAwareContentStore(
    private val notes: NoteContentStore,
    private val documents: DocumentReader
) : NoteContentStore {
    override suspend fun readText(
        vaultPath: String,
        path: RelativePath
    ): Outcome<String, NotesError> {
        if (DocumentFormat.of(path = path) == null) {
            return notes.readText(vaultPath, path)
        }

        return when (val read = documents.read(vaultPath, path)) {
            is Outcome.Success -> Outcome.Success(read.value.text)
            is Outcome.Failure -> Outcome.Failure(NotesError.OpenFailed(path.value))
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
    ): Outcome<Unit, NotesError> = ofNote(path) { notes.replace(vaultPath, path, expected, content) }

    override suspend fun write(
        vaultPath: String,
        path: RelativePath,
        content: String
    ): Outcome<Unit, NotesError> = ofNote(path) { notes.write(vaultPath, path, content) }

    private suspend fun ofNote(
        path: RelativePath,
        write: suspend () -> Outcome<Unit, NotesError>
    ): Outcome<Unit, NotesError> {
        val isDocument = DocumentFormat.of(path = path) != null
        val refused = NotesError.OperationFailed(path.value)
        return if (isDocument) Outcome.Failure(refused) else write()
    }
}
