package app.notekea.core.domain.figures

import kotlin.test.Test
import kotlin.test.assertEquals

/** The figures a text writes, as it writes them and as values, in English or Spanish style. */
class FigureValuesTest {
    @Test
    fun `the figures a text writes are found as written, without the mark that ends the sentence`() {
        val text = "Paid 1,234.50 in May, 38,5 in June, and 2.500."

        assertEquals(
            expected = listOf(
                listOf("1,234.50", "38,5", "2.500"),
                listOf(1_234.5, 38.5, 2_500.0)
            ),
            actual = listOf(FigureValues.writtenIn(text = text), FigureValues.allIn(text = text))
        )
    }
}
