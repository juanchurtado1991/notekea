package app.notekea.documents.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.documents.data.DocumentFixtures
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A PDF's real pages: counted, drawn, and a cited sentence marked on its page only. */
class PdfBoxPagesTest {
    private val vault = Files.createTempDirectory("notekea-pdf").toFile()
    private val pages = PdfBoxPages(JvmAppDispatchers())
    private val path = RelativePath("Guide.pdf")

    @AfterTest
    fun tearDown() {
        vault.deleteRecursively()
    }

    @Test
    fun `pages are counted and drawn, and the sentence is marked on its page`() = runBlocking {
        DocumentFixtures.pdf(File(vault, path.value))

        val count = (
            pages.count(vaultPath = vault.path, path = path) as Outcome.Success
        ).value

        val png = (
            pages.render(
                vaultPath = vault.path,
                path = path,
                page = 1,
                scale = 1f
            ) as Outcome.Success
        ).value

        val image = ImageIO.read(png.inputStream())

        val onItsPage = pages.marks(vault.path, path, 1, DocumentFixtures.SENTENCE)

        val elsewhere = pages.marks(vault.path, path, 0, DocumentFixtures.SENTENCE)

        val mark = onItsPage.single()

        assertEquals(
            listOf<Any?>(2, 612, true, true, 0),
            listOf(
                count,
                image.width,
                mark.left in 0.05f..0.2f,
                mark.top in 0.05f..0.2f,
                elsewhere.size
            )
        )
    }

    // Code review of 2026-11-11: the last PDF opened stayed loaded after its tab closed.
    @Test
    fun `a PDF is let go when its tab closes, and another PDF's release leaves it open`() = runBlocking {
        DocumentFixtures.pdf(File(vault, path.value))

        pages.count(vault.path, path)

        pages.release(vault.path, RelativePath("Other.pdf"))
        val afterOther = settledOpen()

        pages.release(vault.path, path)
        val afterItsOwn = settledOpen()

        assertEquals(
            listOf(true, false),
            listOf(afterOther, afterItsOwn)
        )
    }

    // The code review of 2026-12-11: a PDF changed on disk opened as a new one, and the old version stayed open.
    @Test
    fun `a PDF changed on disk closes its earlier version`() = runBlocking {
        val file = File(vault, path.value)
        DocumentFixtures.pdf(file)
        pages.count(vault.path, path)
        file.appendBytes(byteArrayOf('\n'.code.toByte()))
        file.setLastModified(file.lastModified() + CHANGED_MILLIS)
        pages.count(vault.path, path)
        assertEquals(1, pages.openCount)
    }

    // Whether the PDF is open once the release, done in the background, has run.
    private suspend fun settledOpen(): Boolean {
        delay(SETTLE_MILLIS)
        return pages.openCount > 0
    }

    private companion object {
        const val SETTLE_MILLIS = 300L
        const val CHANGED_MILLIS = 2_000L
    }
}
