package app.notekea.core.documents.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

/**
 * Returns the same text while the document is unchanged; [format] overrides the path's own (a note dropped on the chat,
 * as plain text).
 */
interface DocumentReader {
    suspend fun read(
        vaultPath: String,
        path: RelativePath,
        format: DocumentFormat? = DocumentFormat.of(path)
    ): Outcome<DocumentText, DocumentError>
}
