package app.notekea.core.documents.data

import app.notekea.core.data.JvmAppDispatchers
import app.notekea.core.documents.domain.DocumentError
import app.notekea.core.documents.domain.DocumentPartKind
import app.notekea.core.documents.domain.DocumentText
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every format a vault may hold read by Tika, with the sentence of each found, and what cannot be read told apart. */
class TikaDocumentReaderTest {
    private val vault = Files.createTempDirectory("notekea-documents").toFile()
    private val reader = TikaDocumentReader(JvmAppDispatchers())

    @AfterTest
    fun tearDown() {
        vault.deleteRecursively()
    }

    private fun read(name: String) = runBlocking {
        reader.read(vault.path, RelativePath(name))
    }

    private fun text(name: String): DocumentText = (read(name = name) as Outcome.Success).value

    @Test
    fun `a sentence of each format is found in its text`() {
        DocumentFixtures.pdf(File(vault, "Guide.pdf"))
        DocumentFixtures.docx(File(vault, "Guide.docx"))
        DocumentFixtures.xlsx(File(vault, "Budget.xlsx"))
        DocumentFixtures.pptx(File(vault, "Talk.pptx"))
        DocumentFixtures.html(File(vault, "Guide.html"))
        DocumentFixtures.epub(File(vault, "Guide.epub"))
        DocumentFixtures.odt(File(vault, "Guide.odt"))
        File(vault, "Notes.txt").writeText("Plain text. ${DocumentFixtures.SENTENCE}\n")

        val names = listOf("Guide.pdf", "Guide.docx", "Talk.pptx", "Guide.html", "Guide.epub", "Guide.odt", "Notes.txt")

        val missing = names.filterNot {
            DocumentFixtures.SENTENCE in text(it).text
        }

        val budget = text("Budget.xlsx").text

        assertEquals(
            emptyList<String>() to listOf(true, true),
            missing to listOf("## Sheet: Budget" in budget, "| Tram pass | 40 |" in budget)
        )
    }

    @Test
    fun `a PDF's sentence is on its page, and a slide on its slide`() {
        DocumentFixtures.pdf(File(vault, "Guide.pdf"))
        DocumentFixtures.pptx(File(vault, "Talk.pptx"))
        val pdf = text("Guide.pdf")
        val talk = text("Talk.pptx")

        val page = pdf.partAt(pdf.text.indexOf(DocumentFixtures.SENTENCE))
        val slide = talk.partAt(talk.text.indexOf(DocumentFixtures.SENTENCE))

        assertEquals(
            listOf(DocumentPartKind.PAGE to 2, DocumentPartKind.SLIDE to 1),
            listOf(page?.kind to page?.number, slide?.kind to slide?.number)
        )
    }

    @Test
    fun `a damaged file, a scan without text and a missing file are each told apart`() {
        File(vault, "Broken.pdf").writeBytes(ByteArray(2_000) { it.toByte() })

        DocumentFixtures.pdf(
            File(vault, "Scan.pdf"),
            true
        )

        val broken = read("Broken.pdf")

        assertTrue(broken is Outcome.Failure && broken.error is DocumentError.Unreadable)

        assertEquals(
            listOf<Any?>(DocumentError.NoText, DocumentError.Missing),
            listOf(
                (read(name = "Scan.pdf") as Outcome.Failure).error,
                (read(name = "Gone.pdf") as Outcome.Failure).error
            )
        )
    }

    @Test
    fun `a table keeps its rows whatever its cells hold`() {
        DocumentFixtures.odtWithTable(File(vault, "Costs.odt"))
        DocumentFixtures.docxWithTable(File(vault, "Costs.docx"))

        File(vault, "Costs.html").writeText(
            "<html><body><table><tr><td><h2>Item</h2></td><td>Cost</td></tr></table>" +
                "<h1>After</h1><table><tr><td><p>One</p><p>two</p></td><td>3</td></tr></table></body></html>"
        )

        assertEquals(
            listOf(
                "Costs\n\n| Item | Cost |\n| --- | --- |\n| Tram pass | 40 euros |\n| Ferry | 3 euros |\n\nThe end.\n",
                "| Item | Cost |\n| --- | --- |\n| Tram pass | 40 euros |\n\nThe end.\n",
                "| Item | Cost |\n| --- | --- |\n\n# After\n\n| One two | 3 |\n| --- | --- |\n"
            ),
            listOf("Costs.odt", "Costs.docx", "Costs.html").map { text(it).text }
        )
    }

    @Test
    fun `a table of one cell a row lays the page out, and what it holds is written as it is`() {
        val costs = "<table><tr><td>Item</td><td>Cost</td></tr><tr><td colspan='2'>None</td></tr></table>"
        val section = "<table><tr><td><h2>Skills</h2><ul><li>Kotlin</li><li>Maps</li></ul>$costs</td></tr></table>"

        File(vault, "Resume.html").writeText(
            "<html><body><table><tbody><tr><td><h1>Ana</h1><p>Lisbon</p><p>Porto</p></td></tr>" +
                "<tr><td>$section</td></tr></tbody></table><p>The end.</p></body></html>"
        )

        assertEquals(
            "# Ana\n\nLisbon\n\nPorto\n\n## Skills\n\n- Kotlin\n- Maps\n" +
                "| Item | Cost |\n| --- | --- |\n| None |\n\nThe end.\n",
            text("Resume.html").text
        )
    }

    @Test
    fun `a document changed on disk is read again`() {
        val file = File(vault, "Notes.txt")
        file.writeText("first\n")
        val before = text("Notes.txt").text
        file.writeText("second, longer\n")
        file.setLastModified(file.lastModified() + 2_000)

        assertEquals(
            "first\n" to "second, longer\n",
            before to text("Notes.txt").text
        )
    }
}
