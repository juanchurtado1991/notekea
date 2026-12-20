package app.notekea.cards.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's reviews of 2026-12-01 and 2026-12-02: of eighty cards, the fourteen made from a task or from a row
 * that starts with a date were all not worth studying. And the model points at a line where it copied a sentence.
 */
class StudiedTextTest {
    @Test
    fun `a task is left out, done or to do`() {
        val text =
            "# Colegio\n\n- [x] Taller de inglés — entregado 2026-11-06\n- [ ] Pagar la pensión\n" +
                "> - [ ] Llamar a Paula\n\nDirectora de grupo: Paula Sandoval."

        assertEquals(
            expected = "# Colegio\n\n\n[1] Directora de grupo: Paula Sandoval.",
            actual = StudiedText.of(text = text).text
        )
    }

    @Test
    fun `a line that starts with a date is left out, whatever marks it`() {
        val table = "| Date | What |\n|---|---|"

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
            actual = StudiedText
                .of(text = (listOf(table) + rows).joinToString(separator = "\n"))
                .text
        )
    }

    // The developer's review of 2026-12-03: "Home: What is the renovation budget?", "Renovation budget", of a link
    // alone in an index, and "¿Cuál es la renta mensual?", "[IMPORTE] euros", of a contract's template.
    @Test
    fun `a line of links alone and a line with a template's blank are left out`() {
        val index = "- [[Outline]]\n[[Mortgage]] · [[Car Loan]]\n| [[Sprint 44]] | [[Sprint 45]] |"
        val template = "La renta es de [IMPORTE] euros al mes.\n\nFirmado el {{date}} en Madrid."
        val owner = "- [[Ledger Migration]] — owner [[Priya Castell]]"
        val list = "See the [TODO](https://example.org/todo) list of the team."

        assertEquals(
            expected = "# Home\n\n\n[1] $owner\n\n[2] $list",
            actual = StudiedText.of(text = "# Home\n$index\n$template\n\n$owner\n\n$list").text
        )
    }

    @Test
    fun `each line a card can come from has its number, a heading and a line too short have none`() {
        val text =
            "## Contrato\nInicio: 15/09/2025 · Fin: 14/09/2030\n| Samuel | 2016-06-21 |\n- Lima\n" +
                "- 2026 was the first season\n> 12/20 students passed"

        assertEquals(
            expected = "## Contrato\n[1] Inicio: 15/09/2025 · Fin: 14/09/2030\n[2] | Samuel | 2016-06-21 |\n" +
                "- Lima\n[3] - 2026 was the first season\n[4] > 12/20 students passed",
            actual = StudiedText.of(text = text).text
        )
    }

    @Test
    fun `a card's sentence is its line without its mark, and of a paragraph the sentence its answer is from`() {
        val studied = StudiedText.of(
            text = "- Renta: 870 € al mes\n| Samuel | 2016-06-21 |\n" +
                "It is built from ten years of reporting. The proposal went to three publishers in May."
        )

        assertEquals(
            expected = listOf(
                "Renta: 870 € al mes",
                "Samuel | 2016-06-21",
                "The proposal went to three publishers in May.",
                null
            ),
            actual = listOf(
                studied.lineOf(number = 1)?.sentenceOf(answer = "870 €"),
                studied.lineOf(number = 2)?.sentenceOf(answer = "2016-06-21"),
                studied.lineOf(number = 3)?.sentenceOf(answer = "three publishers"),
                studied.lineOf(number = 4)?.sentenceOf(answer = "three publishers")
            )
        )
    }

    // The code review of 2026-12-20 (X1): a callout's header and a numbered task's box were read as the sentence's.
    @Test
    fun `a card's sentence is past a callout's header and a numbered item's box`() {
        val studied =
            StudiedText.of(text = "> [!note] Renta: 870 € al mes\n1. [/] Deposit: two months of rent")

        assertEquals(
            expected = listOf("Renta: 870 € al mes", "Deposit: two months of rent"),
            actual = listOf(
                studied.lineOf(number = 1)?.sentenceOf(answer = "870 €"),
                studied.lineOf(number = 2)?.sentenceOf(answer = "two months")
            )
        )
    }

    // The 12B's cards of 2026-12-02: one in eight came from a piece of a paragraph cut at its editor's width.
    @Test
    fun `a paragraph cut at its width is one line, and a card's sentence is whole across the cut`() {
        val studied = StudiedText.of(
            text = "Orla Keane has been a journalist in Dublin for eleven years. Her reporting has run in The\n" +
                "Dublin Ledger and in Harbour Weekly. She rents a one-bedroom flat in Dublin 7."
        )

        assertEquals(
            expected = listOf(
                "[1] Orla Keane has been a journalist in Dublin for eleven years. Her reporting has run in The " +
                    "Dublin Ledger and in Harbour Weekly. She rents a one-bedroom flat in Dublin 7.",
                "Her reporting has run in The Dublin Ledger and in Harbour Weekly."
            ),
            actual = listOf(
                studied.text,
                studied.lineOf(number = 1)?.sentenceOf(answer = "The Dublin Ledger and Harbour Weekly")
            )
        )
    }

    // A card's writer reads one line: the headings above it say what the line leaves out.
    @Test
    fun `a line is read as it is shown, under its headings, outermost first`() {
        val studied = StudiedText.of(
            text = "# Delicias 40\n## Contrato\n- Inicio: 01/11/2022 · Fin: 31/10/2027\n## Vecinos\n" +
                "El portero vive en el bajo."
        )

        val lines = listOfNotNull(studied.lineOf(number = 1), studied.lineOf(number = 2))

        val read = lines.map { line ->
            line.shown to line.headings
        }

        assertEquals(
            expected = listOf(
                "- Inicio: 01/11/2022 · Fin: 31/10/2027" to listOf("Delicias 40", "Contrato"),
                "El portero vive en el bajo." to listOf("Delicias 40", "Vecinos")
            ),
            actual = read
        )
    }

    // The developer's review of 2026-12-02: a row alone did not say which of its two amounts was the price.
    @Test
    fun `a table's row is given with its columns' names, its header with no number`() {
        val row = "| [[Tacos al pastor]] (orden de 5) | \$31.20 | \$85 |"

        val studied = StudiedText.of(
            text = "| Platillo | Costo | Precio |\n|---|---|---|\n$row\n| Agua de jamaica | \$7.40 |"
        )

        assertEquals(
            expected = listOf(
                "| Platillo | Costo | Precio |\n|---|---|---|\n" +
                    "[1] Platillo: [[Tacos al pastor]] (orden de 5) | Costo: \$31.20 | Precio: \$85\n" +
                    "[2] | Agua de jamaica | \$7.40 |",
                "[[Tacos al pastor]] (orden de 5) | \$31.20 | \$85"
            ),
            actual = listOf(studied.text, studied.lineOf(number = 1)?.sentenceOf(answer = "\$85"))
        )
    }

    // The developer's rule of 2026-12-02: "What are the tags of the meeting?" is not studied.
    @Test
    fun `the properties Obsidian keeps for itself are left out with their lists, the note's own stay`() {
        val text =
            "---\ntags: [meeting, advisor]\naliases:\n  - Helen's weekly meeting\ninicio_contrato: 2022-11-01\n" +
                "---\n# Meeting"

        assertEquals(
            expected = "---\n[1] inicio_contrato: 2022-11-01\n---\n# Meeting",
            actual = StudiedText.of(text = text).text
        )
    }

    // Suite3 16 (batch 17b, 2026-12-12): no card of a recipe's servings or time, as "servings: 6" was too short.
    @Test
    fun `a fact by its name is a card's line however short, a link, a yes or a short line with no name none`() {
        val text =
            "---\nservings: 6\ntime: 30 min\nurl: https://x.io\nfavorite: yes\n---\n# Arepas\n- Lima\n" +
                "- Ver: [[Maíz]]\nDr. Paz. Sala: 2. 9:00."

        assertEquals(
            expected = "---\n[1] servings: 6\n[2] time: 30 min\nurl: https://x.io\nfavorite: yes\n---\n# Arepas\n" +
                "- Lima\n- Ver: [[Maíz]]\n[3] Dr. Paz. Sala: 2. 9:00.",
            actual = StudiedText.of(text = text).text
        )

        // A short fact in a line of short pieces leaves the line whole, its card's sentence.
        assertEquals(
            expected = "Dr. Paz. Sala: 2. 9:00.",
            actual = StudiedText
                .of(text = text)
                .lineOf(number = 3)
                ?.sentenceOf(answer = "Dr. Paz")
        )
    }

    // The code review of 2026-12-20 (S8): a note's own property said "sí" was a fact to study, as the property's
    // yes or no were "true", "false", "yes" and "no", while the note's text said a "sí" was no fact.
    @Test
    fun `a property that only says yes or no, in any of the ways the cards read it, is no fact of the note`() {
        val text = "---\ntravel insurance bought: sí\nguide booked for the trip: yes.\n---\n# Trip"

        assertEquals(
            expected = emptyList(),
            actual = StudiedText.of(text = text, subject = "Trip").properties
        )
    }

    // The code review of 2026-12-03: a code block's lines were numbered and its "# comment" read as a heading; a
    // skipped level kept the heading before; the note's own cards and an image alone were lines to make cards of.
    @Test
    fun `code, the note's cards and an image alone are no card's line, and a heading is under those of higher levels`() {
        val studied = StudiedText.of(
            text = "# Setup\n### Tools\n### Steps ###\n```bash\n# install the tools\nnpm install --save left-pad\n```\n" +
                "Run the script before the first build.\nWhat runs first?::The script <!--source: x-->\n" +
                "![[Pasted image 20261110115957.png]]"
        )

        assertEquals(
            expected = listOf(
                "# Setup\n### Tools\n### Steps ###\n```bash\n# install the tools\nnpm install --save left-pad\n```\n" +
                    "[1] Run the script before the first build.",
                listOf("Setup", "Steps"),
                null
            ),
            actual = listOf(
                studied.text,
                studied.lineOf(number = 1)?.headings,
                studied.lineOf(number = 2)
            )
        )
    }

    // Suite3 15 and 16 of 2026-12-13: "time: 30 min" and "season: spring" were never chosen; alone, a property reads
    // as a line about the note, not a fact of what it is about.
    @Test
    fun `a property's line is numbered after the note's name, the note's own lines as they are`() {
        val text =
            "---\nservings: 6\ntime: 30 min\ntags: [recipe]\n---\n# Arepas\n\nCook them five minutes a side."

        assertEquals(
            expected = "---\n[1] Arepas, servings: 6\n[2] Arepas, time: 30 min\n---\n# Arepas\n\n" +
                "[3] Cook them five minutes a side.",
            actual = StudiedText.of(text = text, subject = "Arepas").text
        )
    }
}
