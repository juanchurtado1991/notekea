package app.notekea.core.domain.figures

import kotlin.test.Test
import kotlin.test.assertEquals

/** The figures a text writes, as it writes them and as values, in English or Spanish style. */
class FigureValuesTest {
    @Test
    fun `the figures a text writes are found as written, without the mark that ends the sentence`() {
        val text = "Paid 1,234.50 in May, 38,5 in June, and 2.500."

        assertEquals(
            listOf(
                listOf("1,234.50", "38,5", "2.500"),
                listOf(1_234.5, 38.5, 2_500.0)
            ),
            listOf(FigureValues.writtenIn(text), FigureValues.allIn(text))
        )
    }

    // The suite of 2026-12-27: a note's "2 1/2" was read as 2, 1 and 2, and a right 2.5 held back as made up.
    @Test
    fun `a whole number and its fraction are one figure, a bar alone or one past the whole is not`() {
        assertEquals(
            listOf(
                listOf(1.75, 3.0),
                listOf(2.5),
                listOf(0.25),
                listOf(1.0, 2.0),
                listOf(3.0, 10.0, 2.0),
                listOf(3.0, 1.0, 2.0, 2_026.0)
            ),
            listOf(
                "1 3/4 tazas de leche, 3 huevos",
                "2½ cups",
                "¼ Liter Milch",
                "étape 1/2",
                "3 10/2",
                "3 1/2/2026"
            ).map { FigureValues.allIn(it) }
        )
    }

    // The review of 2026-12-28: "2026 4/15" was one figure, and so was one line's last with the next one's first.
    @Test
    fun `a year before a day and the figures of two lines are apart`() {
        assertEquals(
            listOf(
                listOf(2_026.0, 4.0, 15.0),
                listOf(10.0, 0.5),
                listOf(12.0, 5.0),
                listOf(2.5)
            ),
            listOf("Kyoto 2026 4/15 夕食", "卵 10\n½ カップ", "12\n€ 5", "2\u00a0½ Tassen")
                .map { FigureValues.allIn(it) }
        )

        assertEquals(
            listOf(null, "€"),
            FigureValues.partsIn("12\n€ 5").map { it.unit }
        )
    }

    @Test
    fun `the first figure of a cell may have a fraction`() {
        assertEquals(listOf(1.5, 1.5, 12.0), listOf("1 ½ h", "1 1/2 h", "12 h").map { FigureValues.firstIn(it) })
    }
}
