package app.notekea.cards.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CardLimitsTest {
    // The developer's review of 2026-11-27, card 36: the answer dropped "up to … each year".
    @Test
    fun `an answer that drops a limit near what it copies is caught`() {
        assertEquals(
            expected = listOf(listOf("up to"), listOf("hasta", "cada"), listOf("up to", "each")),
            actual = listOf(
                CardLimits.droppedIn(
                    answer = "15% of original amount",
                    sentence = "The term allows up to 15% of the original amount each year as lump sums."
                ),
                CardLimits.droppedIn(
                    answer = "300 USD",
                    sentence = "La póliza cubre hasta 300 USD cada año."
                ),
                CardLimits.droppedIn(
                    answer = "300 USD",
                    sentence = "The policy pays up to 300 USD each year."
                )
            )
        )
    }

    @Test
    fun `an answer that keeps its limits, or a sentence with none near it, passes`() {
        assertEquals(
            expected = listOf(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
            actual = listOf(
                CardLimits.droppedIn(
                    answer = "Hasta 300 USD cada año",
                    sentence = "La póliza cubre hasta 300 USD cada año."
                ),
                CardLimits.droppedIn(
                    answer = "Por transferencia",
                    sentence = "El pago se hace por transferencia."
                ),
                // The developer's review, card 32: "up to" is no limit where no figure stands by it.
                CardLimits.droppedIn(
                    answer = "Vista do Rei viewpoint",
                    sentence = "Drove up to the Vista do Rei viewpoint early."
                ),
                // A shorter limit kept inside a longer one: "máximo" of "como máximo" (the code review of 2026-12-01).
                CardLimits.droppedIn(
                    answer = "Máximo 300 USD",
                    sentence = "Se puede llevar como máximo 300 USD."
                ),
                CardLimits.droppedIn(
                    answer = "Lisboa",
                    sentence = "Cada verano viajamos con la familia a la costa y este año fuimos a Lisboa."
                )
            )
        )
    }
}
