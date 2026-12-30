package app.notekea.core.documents.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

interface DocumentReader {
    suspend fun read(
        vaultPath: String,
        path: RelativePath,
        format: DocumentFormat? = DocumentFormat.of(path)
    ): Outcome<DocumentText, DocumentError>
}
