package app.notekea.chat.domain.turn

import app.notekea.chat.domain.frame.FrameCandidates
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What must not change the frame (`docs/history.md`, "Loop-frame plan", step 2): what a person writes differently, or
 * what a note holds beside its entries. The exams do not cover these; a real vault does.
 */
class FrameInvariantsTest {
    private val note = RelativePath(value = "Casa/Citas.md")

    private val body = """
        # Citas

        ## Próximas
        - 2026-11-24 09:00 — dentista, Clínica Estrela
        - 2026-11-27 18:00 — fisioterapia, espalda
    """.trimIndent()

    private fun entriesOf(task: String, text: String): List<String> = FrameCandidates
        .of(
            task = task,
            paths = listOf(note),
            texts = mapOf(note to text)
        )
        .single()
        .entries

    @Test
    fun `a task written without its accents finds the same entries`() {
        assertEquals(
            expected = entriesOf(task = "mueve la cita del dentista a las 11:00", text = body),
            actual = entriesOf(task = "mueve la cita del dentísta a las 11:00", text = body)
        )
    }

    @Test
    fun `frontmatter, a tag line and a block of code beside the entries change none of them`() {
        val dressed = "---\ntags:\n  - salud\n---\n" + body.replace(
            oldValue = "## Próximas",
            newValue = "#salud\n\n```\n# not a heading\n- not an entry\n```\n\n## Próximas"
        )

        val task = "mueve la cita del dentista a las 11:00"

        assertEquals(
            expected = entriesOf(task = task, text = body),
            actual = entriesOf(task = task, text = dressed)
        )
    }

    @Test
    fun `the entry a task names is shown however long its note`() {
        val many = (1..30).joinToString(separator = "\n") {
            "- 2026-10-%02d 10:00 — revisión $it".format(it)
        }

        val long = "$body\n\n## Pasadas\n$many"

        val shown = entriesOf(task = "mueve la cita del dentista a las 11:00", text = long)

        assertEquals(
            expected = true,
            actual = shown.any {
                "dentista" in it
            }
        )
    }
}
