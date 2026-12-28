package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.figures.FigureValues
import kotlin.test.Test
import kotlin.test.assertEquals

/** The figures a word is written with (a journal's "Spent"), gathered and added by the app, every one of them. */
class WrittenFiguresTest {
    private val journal =
        """
        # Japan journal

        "Spent" is what I spent that day, in yen.

        ## Day 1. Tokyo
        Ramen near the station.
        Spent: 6,400 yen.

        ## Day 2. Tokyo
        Spent: 9,800 yen.

        ## Day 3. Kyoto
        Spent: 19,600 yen.
        """.trimIndent()

    @Test
    fun `every line that writes the word is listed with its heading, and their figures are added`() {
        assertEquals(
            "count: \"spent\" is written on 3 lines in Japan journal:\n" +
                "- Japan journal, under \"Day 1. Tokyo\": Spent: 6,400 yen.\n" +
                "- Japan journal, under \"Day 2. Tokyo\": Spent: 9,800 yen.\n" +
                "- Japan journal, under \"Day 3. Kyoto\": Spent: 19,600 yen.\n" +
                "These 3 figures add up to 35800.\n" +
                "6,400 read as 6400; 9,800 read as 9800; 19,600 read as 19600, as nothing there tells thousands from " +
                "decimals.",
            WrittenFigures.of(
                "spent",
                "Japan journal",
                listOf("Japan journal" to journal)
            )
        )
    }

    @Test
    fun `figures with a fraction are added whole`() {
        val notes = "Flour: 1 1/2 cups\nSugar: ¾ cups"
        val cups = WrittenFigures.of("cups", "Scones", listOf("Scones" to notes)).orEmpty()

        assertEquals(true, "These 2 figures add up to 2.25." in cups)
    }

    @Test
    fun `a figure before the word is its figure too, and a word no line writes gives nothing`() {
        val notes = "Homework 1 (10 points), due 27 August.\nHomework 2 (15 points), due 3 September."

        val points = WrittenFigures.of(
            "points",
            "Statistics",
            listOf("Statistics" to notes)
        )

        val rainfall = WrittenFigures.of(
            "rainfall",
            "Statistics",
            listOf("Statistics" to notes)
        )

        assertEquals(
            listOf(true, null),
            listOf(
                points?.endsWith("These 2 figures add up to 25."),
                rainfall
            )
        )
    }

    // T6: "Homework 1 (10 points), 27 August" read 27, the number after the word.
    @Test
    fun `the number right before the word is its figure, not the one after it`() {
        val notes = "Homework 1 (10 points), 27 August.\nHomework 2 (15 points), 3 September."

        assertEquals(
            true,
            WrittenFigures
                .of(
                    "points",
                    "Statistics",
                    listOf("Statistics" to notes)
                )?.endsWith(suffix = "These 2 figures add up to 25.")
        )
    }

    // The final review of 2026-12-28: "Day 3 spent: 40" read 3, the number before the word.
    @Test
    fun `the figure a word names is its own, whatever number is before it`() {
        val notes = "Tag 3 bezahlt: 40\nTag 4 bezahlt： 25"
        val paid = WrittenFigures.of("bezahlt", "Reise", listOf("Reise" to notes))

        assertEquals("These 2 figures add up to 65.", paid?.lines()?.last())
    }

    @Test
    fun `a line whose figure is not beside the word is said not to be added`() {
        val notes = "bezahlt: 40\nbezahlt: -15\nbezahlt hat Ana die 30 vom Taxi\nbezahlt ist alles"
        val paid = WrittenFigures.of("bezahlt", "Reise", listOf("Reise" to notes)).orEmpty()

        assertEquals(
            "These 2 figures add up to 25.\nNot added, as their figure is not beside \"bezahlt\":\n" +
                "- Reise: bezahlt hat Ana die 30 vom Taxi",
            paid.lines().takeLast(3).joinToString("\n")
        )
    }

    @Test
    fun `figures of two currencies are added apart`() {
        val notes = "bezahlt: 40 €\nbezahlt: $15\nbezahlt: 2,50 €"
        val paid = WrittenFigures.of("bezahlt", "Reise", listOf("Reise" to notes))

        assertEquals("These 3 figures add up to 42.5 € and 15 $.", paid?.lines()?.last())
    }

    // T5: every day's spending was added, also the days the task did not ask about.
    @Test
    fun `the lines a word of the task picks out are added apart from the others`() {
        val counted = WrittenFigures.of(
            "spent",
            "Japan journal",
            listOf("Japan journal" to journal),
            "how much did I spend in Tokyo?"
        )

        assertEquals(
            "Of them, the 2 that write \"tokyo\" add up to 16200, and the other 1 to 19600",
            counted
                ?.substringAfter("35800.\n")
                ?.substringBefore(delimiter = ":")
        )
    }

    // "total" is in one line too, and its sum alone hid the one asked for.
    @Test
    fun `every word of the task that picks lines tells their sum, not the first one alone`() {
        val counted = WrittenFigures.of(
            "spent",
            "Japan journal",
            listOf("Japan journal" to "$journal\n\n## The end\nTotal spent: 35,800 yen."),
            "how much did I spend in total in Kyoto?"
        )

        assertEquals(
            listOf(true, true),
            listOf("write \"total\" add up to 35800,", "write \"kyoto\" add up to 19600,").map {
                it in counted.orEmpty()
            }
        )
    }

    // The code review of 2026-12-01: "1,234.56" was dropped, and 10.1 and 20.2 added up to 30.299999999999997.
    @Test
    fun `a figure with thousands and decimals is read, and a sum is written as a person writes it`() {
        val notes = "Rent: 1,234.56\nWater: 10.1\nPower: 20.2"

        val counted = WrittenFigures.of(
            "paid",
            "Bills",
            listOf("Bills" to notes.lines().joinToString("\n") { "$it paid" })
        )

        assertEquals(
            "These 3 figures add up to 1264.86.",
            counted?.substringAfterLast("\n")
        )
    }

    // The code review of 2026-11-22: "0.125" was read as 125, three digits after one mark taken for thousands.
    @Test
    fun `three digits after a mark are thousands only after one to three digits that do not open with a zero`() {
        val written = listOf("0.125", "0,125", "2.500", "12,000", "1.234.567", "1234.567", "38,5", "1,234.50")

        assertEquals(
            listOf(0.125, 0.125, 2500.0, 12000.0, 1234567.0, 1234.567, 38.5, 1234.5),
            written.map { FigureValues.valueOf(it) }
        )
    }

    // An accent the person leaves out, or the note does, hid every line (2026-12-21).
    @Test
    fun `a word is found with or without its accents, and so is the one that picks its lines`() {
        val notes = "## Café\nPropina: 10\n\n## Avión\nPropina: 20\n\n## Avión de vuelta\nPropina: 30"

        val counted = WrittenFigures.of(
            "propína",
            "Viaje",
            listOf("Viaje" to notes),
            "propinas del avion"
        )

        assertEquals(
            true,
            counted?.contains("Of them, the 2 that write \"avion\" add up to 50, and the other 1 to 10")
        )
    }

    // No list of words says which are common: the vault does, in its own language.
    @Test
    fun `a word many other notes write too picks no lines, and one only these write does`() {
        val notes = "## Nach Kyoto\nAusgaben: 10\n\n## Kyoto\nAusgaben: 20\n\n## Tokyo\nAusgaben: 5"
        val vault = listOf(notes.lowercase()) + List(8) { "nach dem regen" } + "kyoto im herbst"

        val counted = WrittenFigures.of(
            "ausgaben",
            "Reise",
            listOf("Reise" to notes),
            "Ausgaben nach Tagen in Kyoto?",
            vault
        )

        assertEquals(
            true,
            counted?.contains("Of them, the 2 that write \"kyoto\" add up to 30, and the other 1 to 5")
        )
    }
}
