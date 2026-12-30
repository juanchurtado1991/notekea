package app.notekea.feature.documents.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.domain.DocumentError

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
