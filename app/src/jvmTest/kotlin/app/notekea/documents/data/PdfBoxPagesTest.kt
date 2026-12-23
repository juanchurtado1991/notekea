package app.notekea.documents.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.documents.data.DocumentFixtures
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.documents.domain.PageMark
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDType1Font
import org.apache.pdfbox.pdmodel.font.Standard14Fonts
import org.apache.pdfbox.util.Matrix
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.math.abs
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

    @Test
    fun `a sentence is marked where it is drawn, on a cropped page and on a turned one, whichever way it reads`() =
        runBlocking {
            val turns = listOf(0, 90, 180, 270)
            val places = turns.flatMap { page -> turns.map { page to it } }
            val file = File(vault, path.value)

            PDDocument().use { document ->
                places.forEach { (turn, direction) -> document.addPage(croppedPage(document, turn, direction)) }
                document.save(file)
            }

            val far = places.indices.filter { page ->
                val mark = pages.marks(vault.path, path, page, DocumentFixtures.SENTENCE).single()
                val drawn = drawnOn(page)

                val differences = listOf(
                    mark.left - drawn.left,
                    mark.top - drawn.top,
                    mark.left + mark.width - drawn.left - drawn.width,
                    mark.top + mark.height - drawn.top - drawn.height
                )

                differences.any { abs(it) > NEAR }
            }

            assertEquals(emptyList(), far.map { places[it] })
        }

    // A page whose crop box is a part of it, away from its corner, turned [turn], its sentence written at [direction].
    private fun croppedPage(document: PDDocument, turn: Int, direction: Int): PDPage {
        val page = PDPage(PDRectangle(700f, 900f))
        page.cropBox = PDRectangle(100f, 200f, 400f, 600f)
        page.rotation = turn

        PDPageContentStream(document, page).use { content ->
            content.beginText()
            content.setFont(PDType1Font(Standard14Fonts.FontName.HELVETICA), 8f)
            content.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(direction.toDouble()), 310f, 470f))
            content.showText(DocumentFixtures.SENTENCE)
            content.endText()
        }

        return page
    }

    // Where the page's ink is, as a mark says it.
    private suspend fun drawnOn(page: Int): PageMark {
        val png = (pages.render(vault.path, path, page, 1f) as Outcome.Success).value
        val image = ImageIO.read(png.inputStream())

        val ink = (0 until image.width).flatMap { x ->
            (0 until image.height).filter { y -> image.getRGB(x, y) and 0xFF < DARK }.map { x to it }
        }

        val left = ink.minOf { it.first }
        val top = ink.minOf { it.second }

        return PageMark(
            left / image.width.toFloat(),
            top / image.height.toFloat(),
            (ink.maxOf { it.first } + 1 - left) / image.width.toFloat(),
            (ink.maxOf { it.second } + 1 - top) / image.height.toFloat()
        )
    }

    // Whether the PDF is open once the release, done in the background, has run.
    private suspend fun settledOpen(): Boolean {
        delay(SETTLE_MILLIS)
        return pages.openCount > 0
    }

    private companion object {
        const val SETTLE_MILLIS = 300L
        const val CHANGED_MILLIS = 2_000L
        const val DARK = 128

        // A letter's height is measured without its tail and with some air: a few points of a page of hundreds.
        const val NEAR = 0.02f
    }
}
