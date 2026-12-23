package app.notekea.core.notes.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FuzzyMatcherTest {
    private val matcher = FuzzyMatcher()

    @Test
    fun `the letters must appear in order, not necessarily together`() {
        assertEquals(
            listOf(0..0, 8..10),
            matcher.match("pfag", PASTA)?.ranges
        )

        assertNull(
            matcher.match("gafp", PASTA)
        )
    }

    @Test
    fun `letter case, accents and spaces in the search are ignored`() {
        assertEquals(
            listOf(listOf(0..3), listOf(0..3), listOf(0..4, 8..10)),
            listOf(
                matcher.match("cafe", CAFE),
                matcher.match("CAFÉ", "cafe"),
                matcher.match("pasta fag", PASTA)
            ).map { it?.ranges }
        )
    }

    @Test
    fun `a name with its accents apart matches as one with them joined, its letters lit with their accents`() {
        val apart = matcher.match("cafes", "Mis cafe\u0301s")
        val joined = matcher.match("cafes", "Mis caf\u00E9s")

        assertEquals(
            listOf(joined?.score, listOf(4..9), listOf(4..8)),
            listOf(apart?.score, apart?.ranges, joined?.ranges)
        )
    }

    @Test
    fun `the best placement is highlighted, at the start of a word rather than the first letters found`() {
        assertEquals(
            listOf(17..18),
            matcher.match("ar", CAFE)?.ranges
        )
    }

    @Test
    fun `a match at the start and with letters together ranks above one inside a longer text`() {
        val scores = listOf(AREPAS, CAFE, "Prepare dough").map {
            matcher.match("are", it)?.score
        }

        assertTrue(
            scores.zipWithNext().all { (better, worse) ->
                better!! > worse!!
            },
            "$scores"
        )
    }

    @Test
    fun `an empty search matches everything with no highlight`() {
        assertEquals(
            FuzzyMatch.EVERYTHING,
            matcher.match("  ", AREPAS)
        )
    }

    companion object {
        private const val AREPAS = "Arepas"
        private const val CAFE = "Café con leche y arepas"
        private const val PASTA = "Pasta e fagioli"
    }
}
