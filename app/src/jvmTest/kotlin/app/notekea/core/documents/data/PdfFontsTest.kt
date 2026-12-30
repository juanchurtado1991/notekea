package app.notekea.core.documents.data

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.platform.data.JvmAppDispatchers
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.runBlocking

/** Only proves it run alone: earlier PDFBox use in the same JVM has already scanned the fonts. */
class PdfFontsTest {
    @Test
    fun `a PDF whose font is not embedded is read with no font scan and no cache written`() = runBlocking {
        val vault = Files.createTempDirectory("notekea-fonts").toFile()
        val cacheFolder = Files.createTempDirectory("notekea-font-cache").toFile()
        System.setProperty(CACHE_PROPERTY, cacheFolder.path)

        // Made outside PDFBox: building a PDF with it would look its font up first.
        val bytes = PdfFontsTest::class
            .java
            .getResourceAsStream("/documents/$PDF")!!
            .readBytes()

        File(vault, PDF).writeBytes(bytes)

        val read = TikaDocumentReader(dispatchers = JvmAppDispatchers()).read(vault.path, RelativePath(PDF))

        assertEquals(
            listOf<Any?>(true, emptyList<String>()),
            listOf(read is Outcome.Success, cacheFolder.list().orEmpty().toList())
        )
    }

    private companion object {
        const val PDF = "Unembedded font.pdf"
        const val CACHE_PROPERTY = "pdfbox.fontcache"
    }
}
