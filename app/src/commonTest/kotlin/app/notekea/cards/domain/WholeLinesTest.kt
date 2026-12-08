package app.notekea.cards.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The 12B's cards of 2026-12-02: one in eight came from a piece of a paragraph its editor had cut at the width, and
 * asked for half a sentence ("Where has her housing reporting run?", "The Dublin").
 */
class WholeLinesTest {
    @Test
    fun `a paragraph cut at its width is one line again, the line its writer ended stays apart`() {
        val lines = listOf(
            "Her housing reporting has run in the Ledger, in Harbour Weekly and in The",
            "Atlantic Current since 2015, and she rents a one-bedroom flat in Dublin 7",
            "for 1,450 euros a month.",
            "Paid: yes"
        )

        assertEquals(
            expected = listOf(
                "Her housing reporting has run in the Ledger, in Harbour Weekly and in The " +
                    "Atlantic Current since 2015, and she rents a one-bedroom flat in Dublin 7 " +
                    "for 1,450 euros a month.",
                "Paid: yes"
            ),
            actual = WholeLines.of(lines = lines)
        )
    }

    @Test
    fun `an item of a list goes on in the line under it, and the next item starts its own`() {
        val lines = listOf(
            "- Chalecos salvavidas para los niños, y preguntar si tienen talla para",
            "  Lucía antes de pagar el tour.",
            "- Almuerzo incluido."
        )

        assertEquals(
            expected = listOf(
                "- Chalecos salvavidas para los niños, y preguntar si tienen talla para " +
                    "Lucía antes de pagar el tour.",
                "- Almuerzo incluido."
            ),
            actual = WholeLines.of(lines = lines)
        )
    }

    @Test
    fun `what is no paragraph stays as written, properties, code, a table's rows and short lines`() {
        val lines = listOf(
            "---",
            "summary: the flat on Delicias street, rented since 2022 to the same tenant",
            "status: rented",
            "---",
            "```",
            "val reporting = listOf(\"Ledger\", \"Harbour Weekly\", \"Atlantic Current\")",
            "println(reporting)",
            "```",
            "| Samuel | 2016-06-21 | a cell that makes this row wider than any other |",
            "| Lucía | 2019-03-02 |",
            "Inicio: 01/11/2022",
            "Fin: 31/10/2027"
        )

        assertEquals(
            expected = lines,
            actual = WholeLines.of(lines = lines)
        )
    }

    // A CV's PDF, in narrow columns: the card's quote and answer stopped at "de todos los" (dogfood 2026-12-08).
    @Test
    fun `a narrow line that stops mid-sentence goes on in the next, one that ends a sentence does not`() {
        val lines = listOf(
            "Business Hub gestionó los presupuestos",
            "y cronogramas de todos los",
            "proyectos del área.",
            "Lideró un equipo de cinco"
        )

        assertEquals(
            expected = listOf(
                "Business Hub gestionó los presupuestos y cronogramas de todos los proyectos del área.",
                "Lideró un equipo de cinco"
            ),
            actual = WholeLines.of(lines = lines)
        )
    }

    // The review of #198: a list written a line an item, fields and a break its writer put stay apart.
    @Test
    fun `lines that are no prose, fields or a break written on purpose stay apart`() {
        val lines = listOf(
            "Ingredientes",
            "harina de maíz",
            "agua",
            "",
            "autor:: Frank Herbert",
            "género:: ciencia ficción.",
            "",
            "Llamar a Ana el lunes  ",
            "para el presupuesto."
        )

        assertEquals(
            expected = lines,
            actual = WholeLines.of(lines = lines)
        )
    }
}
