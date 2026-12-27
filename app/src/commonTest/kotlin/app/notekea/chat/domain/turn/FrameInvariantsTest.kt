package app.notekea.chat.domain.turn

import app.notekea.chat.domain.frame.CandidateLines
import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.chat.domain.frame.SaidWords
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** What must not change the frame: what a person writes differently, or what a note holds beside its entries. */
class FrameInvariantsTest {
    private val note = RelativePath("Casa/Citas.md")

    private val body =
        """
        # Citas

        ## Próximas
        - 2026-11-24 09:00 — dentista, Clínica Estrela
        - 2026-11-27 18:00 — fisioterapia, espalda
        """.trimIndent()

    private fun entriesOf(task: String, text: String): List<String> = FrameCandidates
        .of(
            task,
            listOf(note),
            mapOf(note to text)
        ).single()
        .let { CandidateLines.of(SaidWords(task, ""), it, listOf(it), null) }
        .fitting()
        .map { it.line }

    @Test
    fun `a task written without its accents finds the same entries`() {
        assertEquals(
            List(2) { listOf("- 2026-11-24 09:00 — dentista, Clínica Estrela") },
            listOf("la cita del dentista", "la cita del dentísta").map { entriesOf(it, body) }
        )
    }

    @Test
    fun `frontmatter, a tag line and a block of code beside the entries change none of them`() {
        val dressed = "---\ntags:\n  - salud\n---\n" + body.replace(
            "## Próximas",
            "#salud\n\n```\n# not a heading\n- not an entry\n```\n\n## Próximas"
        )

        val task = "la cita del dentista"

        assertEquals(
            entriesOf(task, body),
            entriesOf(task, dressed)
        )
    }

    @Test
    fun `the entry a task names is found however long its note`() {
        val many = (1..30).joinToString("\n") {
            "- 2026-10-%02d 10:00 — revisión $it".format(it)
        }

        val long = "$body\n\n## Pasadas\n$many"

        val shown = entriesOf("la cita del dentista", long)

        assertEquals(
            listOf("- 2026-11-24 09:00 — dentista, Clínica Estrela"),
            shown
        )
    }
}
