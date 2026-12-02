package app.notekea.cards.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's reviews of 2026-12-01 and 2026-12-02: of eighty cards, the fourteen made from a task or from a row
 * that starts with a date were all not worth studying.
 */
class StudiedTextTest {
    @Test
    fun `a task is left out, done or to do`() {
        val text =
            "# Colegio\n\n- [x] Taller de inglés — entregado 2026-11-06\n- [ ] Pagar la pensión\n" +
                "> - [ ] Llamar a Paula\n\nDirectora de grupo: Paula Sandoval."

        assertEquals(
            expected = "# Colegio\n\n\nDirectora de grupo: Paula Sandoval.",
            actual = StudiedText.of(text = text)
        )
    }

    @Test
    fun `a line that starts with a date is left out, whatever marks it`() {
        val table = "| Date | What | Cost |\n|---|---|---|"

        val rows = listOf(
            "- 2026-11-01 — hielo y naranjas: \$370",
            "| 2026-08-21 | Transcription service | €60.00 |",
            "- **2026-11-02**: back on track",
            "- [[2026-11-02 Money Meeting]]",
            "3. 15/09/2025 firma del contrato",
            "2026-10-10 09:00 packing boxes"
        )

        assertEquals(
            expected = table,
            actual = StudiedText.of(
                text = (listOf(table) + rows).joinToString(separator = "\n")
            )
        )
    }

    @Test
    fun `a date further in a line, a year and a count stay`() {
        val text =
            "Inicio: 15/09/2025 · Fin: 14/09/2030\n| Samuel | 2016-06-21 |\n- 2026 was the first season\n" +
                "- 12/20 students passed\n- A list item"

        assertEquals(
            expected = text,
            actual = StudiedText.of(text = text)
        )
    }
}
