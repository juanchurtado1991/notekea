package app.notekea.feature.cards.domain.making

import kotlin.test.Test
import kotlin.test.assertEquals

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

        val alike = options.take(n = 3).map { ChoiceShape.isAlike(it, right) }

        assertEquals(listOf(true, false, false, true), alike + ChoiceShape.isAlike(options.last(), "Lima"))
    }
}
