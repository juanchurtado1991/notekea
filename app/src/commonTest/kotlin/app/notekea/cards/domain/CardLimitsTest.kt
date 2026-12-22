package app.notekea.cards.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CardLimitsTest {
    // The developer's review of 2026-11-27, card 36: the answer dropped "up to … each year".
    @Test
    fun `an answer that drops a limit near what it copies is caught`() {
        assertEquals(
            listOf(listOf("up to"), listOf("hasta", "cada"), listOf("up to", "each")),
            listOf(
                CardLimits.droppedIn(
                    "15% of original amount",
                    "The term allows up to 15% of the original amount each year as lump sums."
                ),
                CardLimits.droppedIn(
                    "300 USD",
                    "La póliza cubre hasta 300 USD cada año."
                ),
                CardLimits.droppedIn(
                    "300 USD",
                    "The policy pays up to 300 USD each year."
                )
            )
        )
    }

    @Test
    fun `an answer that keeps its limits, or a sentence with none near it, passes`() {
        assertEquals(
            listOf(emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
            listOf(
                CardLimits.droppedIn(
                    "Hasta 300 USD cada año",
                    "La póliza cubre hasta 300 USD cada año."
                ),
                CardLimits.droppedIn(
                    "Por transferencia",
                    "El pago se hace por transferencia."
                ),
                // The developer's review, card 32: "up to" is no limit where no figure stands by it.
                CardLimits.droppedIn(
                    "Vista do Rei viewpoint",
                    "Drove up to the Vista do Rei viewpoint early."
                ),
                // A shorter limit kept inside a longer one: "máximo" of "como máximo" (the code review of 2026-12-01).
                CardLimits.droppedIn(
                    "Máximo 300 USD",
                    "Se puede llevar como máximo 300 USD."
                ),
                CardLimits.droppedIn(
                    "Lisboa",
                    "Cada verano viajamos con la familia a la costa y este año fuimos a Lisboa."
                )
            )
        )
    }
}
