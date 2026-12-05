package app.notekea.core.documents.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

/**
 * Reads a document of the vault as [DocumentText] (Tika on desktop), the same text while it is unchanged; [format] is
 * the path's own unless the caller reads it as another (a note dropped on the chat, as plain text).
 */
interface DocumentReader {
    suspend fun read(
        vaultPath: String,
        path: RelativePath,
        format: DocumentFormat? = DocumentFormat.of(path = path)
    ): Outcome<DocumentText, DocumentError>
}
