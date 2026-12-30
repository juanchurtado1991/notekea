package app.notekea.autotest

import app.notekea.autotest.cases.m3.StatedFigures
import kotlin.test.Test
import kotlin.test.assertEquals

class StatedFiguresTest {
    @Test
    fun `an amount is one figure however it is written and in any language`() {
        val replies = listOf(
            "It takes 2 1/2 cups [1].",
            "Der Teig braucht 2,5 Tassen Wasser.",
            "Il faut 2½ tasses d'eau.",
            "生地には水が2.5カップ必要です。"
        )

        assertEquals(replies.map { setOf(2.5) }, replies.map { StatedFigures.of(it) })
    }

    @Test
    fun `an amount of something else is no amount of the unit asked for`() {
        val replies = listOf(
            "It takes **2 1/2** cups of water, for 5 people.",
            "2.5 US cups [1]",
            "It rests 5 hours.",
            "It takes 5. The cups are on the shelf."
        )

        assertEquals(
            listOf(setOf(2.5), setOf(2.5), emptySet(), emptySet()),
            replies.map { StatedFigures.of(it, "cup") }
        )
    }

    @Test
    fun `another amount beside it is told, a list's numbers and a citation's are not`() {
        assertEquals(
            listOf(setOf(5.0, 10.0), setOf(5.0), setOf(25.0), setOf(0.5)),
            listOf("5-10 minutes", "1. Rest it for 5 minutes [3]", "25 minutes", "½ cup").map { StatedFigures.of(it) }
        )
    }
}
