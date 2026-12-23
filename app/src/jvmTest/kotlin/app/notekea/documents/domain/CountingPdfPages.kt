package app.notekea.documents.domain

import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.CompletableDeferred
import kotlin.io.encoding.Base64

/**
 * A PDF whose pages are one dot each: the first [brokenRenders] throw, and a page is drawn once [renderGate], if any,
 * opens; it has [pageCount] pages; [rendered] lists those drawn and [releases] counts the times it was let go.
 */
class CountingPdfPages : PdfPages {
    var releases = 0
    var pageCount = 3
    var brokenRenders = 0
    var renderGate: CompletableDeferred<Unit>? = null
    val rendered = mutableListOf<Int>()

    override suspend fun count(
        vaultPath: String,
        path: RelativePath
    ): Outcome<Int, DocumentError> = Outcome.Success(pageCount)

    override suspend fun render(
        vaultPath: String,
        path: RelativePath,
        page: Int,
        scale: Float
    ): Outcome<ByteArray, DocumentError> {
        renderGate?.await()
        if (brokenRenders-- > 0) error(BROKEN)
        rendered += page
        return Outcome.Success(Base64.decode(PNG))
    }

    override suspend fun marks(
        vaultPath: String,
        path: RelativePath,
        page: Int,
        passage: String
    ): List<PageMark> = emptyList()

    override fun release(vaultPath: String, path: RelativePath) {
        releases += 1
    }

    private companion object {
        const val BROKEN = "The PDF broke"
        const val PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII="
    }
}
