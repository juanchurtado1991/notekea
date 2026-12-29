package app.notekea.core.domain.figures

import kotlin.test.Test
import kotlin.test.assertEquals

/** The figures a written note may hold: those its sources write and those worked out from them. */
class BackedFiguresTest {
    private val sources = listOf(
        "Rent: 1,250.00, due 12.03.2026",
        "Lamp: 45.50\nDesk: 310\nChair: 120"
    )

    @Test
    fun `what a table's column or a list adds up to is backed, and any other total is not`() {
        val table =
            """
            | Item | Price |
            |---|---|
            | Lamp | 45.50 |
            | Desk | 310 |
            | Chair | 120 |
            """.trimIndent()

        val list = "- Lamp: 45.50\n- Desk: 310"

        assertEquals(
            listOf(emptyList(), listOf("476.50"), emptyList(), listOf("365")),
            listOf(
                missingIn("$table\n| **Total** | **475.50** |"),
                missingIn("$table\n\nTotal: 476.50"),
                missingIn("$list\n\nTotal: 355.50"),
                missingIn("$list\n\nTotal: 365")
            )
        )
    }

    @Test
    fun `the sum and the difference of two figures of a line are backed on that line only`() {
        assertEquals(
            listOf(emptyList(), emptyList(), listOf("190")),
            listOf(
                missingIn("Desk 310 and chair 120: 430 together."),
                missingIn("The desk (310) costs 190 more than the chair (120)."),
                missingIn("Desk 310, chair 120.\nThat is 190 more.")
            )
        )
    }

    @Test
    fun `a figure is one value however it is written, and one that is no value is backed as it is written`() {
        assertEquals(
            listOf(emptyList(), listOf("1251"), emptyList(), listOf("13.03.2026")),
            listOf(
                missingIn("The rent is 1250, or 1.250,00."),
                missingIn("The rent is 1251."),
                missingIn("Due 12.03.2026."),
                missingIn("Due 13.03.2026.")
            )
        )
    }

    // The review of 2026-12-20: a row without its closing pipe was read as a line, its figures shifted a column.
    @Test
    fun `a table's rows without their closing pipe keep their columns`() {
        val table = "| Item | Price | Spare\n| Lamp | 45.50 | 120\n| Desk |  | 310"

        assertEquals(
            emptyList(),
            missingIn("$table\n\nSpare in all: 430")
        )
    }

    @Test
    fun `a figure with three decimals backs itself written shorter`() {
        assertEquals(
            listOf("1,35"),
            BackedFigures.missingIn("Farina: 1,25 kg o 1,35 kg", listOf("Farina: 1,250 kg"))
        )
    }

    private fun missingIn(text: String): List<String> = BackedFigures.missingIn(
        text,
        sources
    )
}
