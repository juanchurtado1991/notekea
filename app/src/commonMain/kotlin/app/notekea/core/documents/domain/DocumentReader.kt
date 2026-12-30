package app.notekea.core.documents.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath

interface DocumentReader {
    suspend fun read(
        vaultPath: String,
        path: RelativePath,
        format: DocumentFormat? = DocumentFormat.of(path)
    ): Outcome<DocumentText, DocumentError>
}
