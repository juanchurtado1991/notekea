package app.notekea.core.domain.figures

import kotlin.test.Test
import kotlin.test.assertEquals

/** A figure is read as the text it is in writes its figures, with its sign and its unit. */
class FigureReaderTest {
    private fun read(text: String): List<Triple<Double, String?, Boolean>> = FigureReader(text)
        .allIn(text)
        .map { Triple(it.value, it.unit, it.isUnclear) }

    private fun valuesOf(text: String): List<Double> = FigureReader(text).allIn(text).map { it.value }

    // The final review of 2026-12-28: "1.234" was 1234 for a tally and 1.234 for a calculation.
    @Test
    fun `a mark for thousands or decimals is read as the other figures of the text show`() {
        assertEquals(
            listOf(
                listOf(1.234, 0.5),
                listOf(1234.0, 12.5),
                listOf(1234.0, 1_000_000.0),
                listOf(1234.0)
            ),
            listOf("Mehl 1.234 kg, Salz 0.5 kg", "1.234 kg, 12,5 kg", "1.234 и 1.000.000", "1.234").map(::valuesOf)
        )
    }

    @Test
    fun `it is unclear only when nothing in the text tells`() {
        assertEquals(
            listOf(listOf(true), listOf(false, false), listOf(false, false), listOf(false)),
            listOf("Miete 1.250", "Miete 1.250, Strom 38,50", "家賃 1,250、電気 38.50", "0.125").map { text ->
                read(text).map { (_, _, isUnclear) -> isUnclear }
            }
        )
    }

    @Test
    fun `an hour never makes a price's thousands decimals, and the marks of another unit may confirm them`() {
        assertEquals(
            listOf(
                listOf(Triple(10.3, null, false), Triple(1250.0, "€", true)),
                listOf(Triple(0.6, null, false), Triple(1240.0, "€", false))
            ),
            listOf("Um 10.30 Uhr Miete 1.250 €", "Roble 0,6 m³, 1.240 €").map(::read)
        )
    }

    @Test
    fun `a minus is part of a figure, and a range, a word or a list's mark has none`() {
        assertEquals(
            listOf(
                listOf(-45.0, 38.0),
                listOf(-45.0, -7.5),
                listOf(3.0, 5.0),
                listOf(19.0),
                listOf(45.0)
            ),
            listOf("Rabatt: -45, Brot 38", "| -€45 | €−7.50 |", "Seiten 3-5", "covid-19", "- 45 Eier").map(::valuesOf)
        )
    }

    @Test
    fun `a date and a time of the day are no figures`() {
        assertEquals(listOf(38.0), valuesOf("2026-08-05 18:30 Benzin 38"))
    }

    @Test
    fun `a cell is a figure when it says nothing else`() {
        val reader = FigureReader("")

        assertEquals(
            listOf(870.0, -45.0, null, null, null),
            listOf(" 870 € ", "-45", "4 Personen", "3-5", "2026-08-05").map { reader.wholeOf(it)?.value }
        )
    }
}
