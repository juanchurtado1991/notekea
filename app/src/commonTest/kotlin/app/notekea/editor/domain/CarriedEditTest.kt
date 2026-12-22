package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CarriedEditTest {
    @Test
    fun `a rewrite before or after the person's edit is made on their text too`() {
        assertEquals(
            listOf(
                "Intro, mine.\n\nSee [[Reina]].\n",
                "See [[Reina]].\n\nMine at the end.\n"
            ),
            listOf(
                carried(
                    "Intro.\n\nSee [[Arepas]].\n",
                    "Intro.\n\nSee [[Reina]].\n",
                    "Intro, mine.\n\nSee [[Arepas]].\n"
                ),
                carried(
                    "See [[Arepas]].\n",
                    "See [[Reina]].\n",
                    "See [[Arepas]].\n\nMine at the end.\n"
                )
            )
        )
    }

    @Test
    fun `a rewrite that leaves the text alone carries nothing, whatever was typed`() {
        assertEquals(
            "Typed at the end.",
            carried("Typed", "Typed", "Typed at the end.")
        )
    }

    @Test
    fun `an edit to the part the rewrite changed, or right next to it, is left to the person`() {
        assertNull(
            CarriedEdit.of(
                "See [[Arepas]].\n",
                "See [[Reina]].\n",
                "See [[Arepa]].\n"
            )
        )

        assertNull(
            CarriedEdit.of(
                "See [[Arepas]].\n",
                "See [[Reina]].\n",
                "See [[Arepas2]].\n"
            )
        )
    }

    @Test
    fun `an offset stays before the changed part, moves with the text after it, and leaves it at its end`() {
        val before = "See [[Arepas]] now"
        val after = "See [[Reina]] now"

        assertEquals(
            listOf(2, 14, 11),
            listOf(2, 15, 9).map {
                CarriedEdit.offsetAfter(it, before, after)
            }
        )
    }

    private fun carried(base: String, theirs: String, mine: String): String? {
        val edit = CarriedEdit.of(base, theirs, mine) ?: return null

        return mine.replaceRange(
            edit.start,
            edit.end,
            edit.replacement
        )
    }
}
