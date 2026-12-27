package app.notekea.chat.domain.frame

import kotlin.test.Test
import kotlin.test.assertEquals

/** The names, numbers and codes a text writes, which tell one entry from another. */
class FrameWordsTest {
    @Test
    fun `a name is a word with a capital, and a number or a code is taken whole`() {
        assertEquals(
            listOf(
                setOf("ana", "11:00", "2026-038"),
                setOf("11:00", "2026-038")
            ),
            listOf(
                FrameWords.namesOf("call Ana at 11:00 about 2026-038"),
                FrameWords.codesOf("call Ana at 11:00 about 2026-038")
            )
        )
    }

    @Test
    fun `a word is found again as the text writes it, one joined by a hyphen whole`() {
        assertEquals(
            listOf("Reunión", "E-Bike", "Paulas", "visita"),
            listOf("reunion", "e-bike", "paulas", "visita").map {
                FrameWords.asWrittenIn("la Reunión de Paulas E-Bike", it)
            }
        )
    }

    // The code review of 2026-11-30: a number was one that starts it.
    @Test
    fun `a number or a code is alike only itself`() {
        assertEquals(
            listOf(true, false, false),
            listOf(
                FrameWords.isAlike("1044", "1044"),
                FrameWords.isAlike("1044", "104412"),
                FrameWords.isAlike("r-05", "r-055")
            )
        )
    }

    // An ending was a word's own only in English and Spanish: "Rezepte" was no "Rezept".
    @Test
    fun `a word is alike one it starts, two letters longer at most, in any language`() {
        assertEquals(
            listOf(true, true, true, true, true, false, false),
            listOf(
                "cita" to "citas",
                "cotizacion" to "cotizaciones",
                "rezept" to "rezepte",
                "резепт" to "резепты",
                "luis" to "luisa",
                "call" to "callouts",
                "car" to "card"
            ).map { (one, other) -> FrameWords.isAlike(one, other) }
        )
    }

    // The code review of 2026-12-01: a second accent table, short of the notes' search's, left Zoë apart from Zoe.
    @Test
    fun `a word is folded as the notes' search folds it`() {
        assertEquals(
            setOf("zoe", "muller"),
            FrameWords.of("Zoë Müller")
        )
    }
}
