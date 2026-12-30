package app.notekea.feature.documents.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.documents.data.PdfFonts
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.platform.data.pngBytes
import app.notekea.feature.documents.domain.PageMark
import app.notekea.feature.documents.domain.PdfPages
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.apache.pdfbox.Loader
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.rendering.PDFRenderer

class PdfBoxPages(private val dispatchers: AppDispatchers) : PdfPages {
    private val lock = Mutex()

    // A release closes the PDF after any page being drawn, without the closed tab waiting.
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)

    internal val openCount: Int get() = open.size

    private val open = LinkedHashMap<String, PDDocument>(MOST_OPEN, LOAD_FACTOR, true)

    override suspend fun count(vaultPath: String, path: RelativePath): Outcome<Int, DocumentError> = withDocument(
        vaultPath,
        path
    ) { it.numberOfPages }

    override suspend fun render(
        vaultPath: String,
        path: RelativePath,
        page: Int,
        scale: Float
    ): Outcome<ByteArray, DocumentError> = withDocument(vaultPath, path) { document ->
        PDFRenderer(document).renderImage(page, scale).pngBytes()
    }

    override suspend fun marks(
        vaultPath: String,
        path: RelativePath,
        page: Int,
        passage: String
    ): List<PageMark> {
        val found = withDocument(vaultPath, path) { document ->
            PageTextPositions.marksOf(document, page, passage)
        }

        return found.valueOrNull().orEmpty()
    }

    override fun release(vaultPath: String, path: RelativePath) {
        val file = File(vaultPath, path.value).absolutePath

        scope.launch {
            lock.withLock { close(file) }
        }
    }

    private suspend fun <T> withDocument(
        vaultPath: String,
        path: RelativePath,
        block: (PDDocument) -> T
    ): Outcome<T, DocumentError> = withContext(dispatchers.io) {
        lock.withLock {
            try {
                Outcome.Success(block(documentOf(File(vaultPath, path.value))))
            } catch (exception: Exception) {
                if (exception is kotlinx.coroutines.CancellationException) throw exception
                val message = exception.message ?: exception.toString()
                Outcome.Failure(DocumentError.Unreadable(message))
            }
        }
    }

    private fun documentOf(file: File): PDDocument {
        val key = "${file.absolutePath}|${file.length()}|${file.lastModified()}"

        open[key]?.let {
            return it
        }

        // An earlier version of the file left open keeps it locked on Windows.
        close(file.absolutePath)

        if (open.size >= MOST_OPEN) {
            val oldest = open.keys.first()
            open.remove(oldest)?.close()
        }

        PdfFonts.useBundledOnly()
        val document = Loader.loadPDF(file)
        open[key] = document

        return document
    }

    private fun close(file: String) {
        open
            .keys
            .filter { it.startsWith("$file|") }
            .forEach { open.remove(it)?.close() }
    }

    private companion object {
        const val MOST_OPEN = 3
        const val LOAD_FACTOR = 0.75f
    }
}
