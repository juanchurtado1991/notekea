package app.notekea.documents.domain

import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

interface PdfPages {
    suspend fun count(vaultPath: String, path: RelativePath): Outcome<Int, DocumentError>

    suspend fun render(
        vaultPath: String,
        path: RelativePath,
        page: Int,
        scale: Float
    ): Outcome<ByteArray, DocumentError>

    suspend fun marks(
        vaultPath: String,
        path: RelativePath,
        page: Int,
        passage: String
    ): List<PageMark>

    fun release(vaultPath: String, path: RelativePath)
}
