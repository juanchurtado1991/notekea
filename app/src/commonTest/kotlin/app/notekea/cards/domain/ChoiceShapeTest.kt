package app.notekea.cards.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** A wrong option shaped like the right answer, so it does not give the answer away (dogfood 2026-12-08). */
class ChoiceShapeTest {
    @Test
    fun `a wrong option has a number when the answer has one and about as many words`() {
        val right = "más de 7 años"

        val options = listOf(
            "más de 10 años",
            "casi una década de desarrollo de interfaces dinámicas",
            "un historial de más de cinco años en diseño UX",
            "Bogotá D.C."
        )

        val alike = options.take(n = 3).map { ChoiceShape.isAlike(wrong = it, right = right) }

        assertEquals(
            expected = listOf(true, false, false, true),
            actual = alike + ChoiceShape.isAlike(
                wrong = options.last(),
                right = "Lima"
            )
        )
    }
}
