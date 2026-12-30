package app.notekea.cards.eval

import app.notekea.feature.cards.domain.making.ProposedCard
import kotlin.test.Test
import kotlin.test.assertEquals

/** How the cards' set judges a kept card by the code: its answer held by its sentence, and where that sentence is. */
class CardsGradeTest {
    private fun card(
        answer: String,
        sentence: String
    ) = ProposedCard("?", answer, sentence)

    @Test
    fun `an answer is held when its sentence writes each of its words and figures, accents and case aside`() {
        assertEquals(
            listOf(true, true, false, true, false),
            listOf(
                CardsGrade.isHeld(
                    card("Lima", "The capital of Peru is Lima.")
                ),
                CardsGrade.isHeld(
                    card("el Rímac", "Lima está junto al rio Rimac")
                ),
                CardsGrade.isHeld(
                    card("Cusco", "The capital of Peru is Lima.")
                ),
                CardsGrade.hasFigures(
                    card("1,200 USD", "It cost 1200 USD in all.")
                ),
                CardsGrade.hasFigures(
                    card("38 days", "The trip took 380 days.")
                )
            )
        )
    }

    @Test
    fun `a sentence's place and the part of a note several cover, overlaps counted once`() {
        val text = "aaaa bbbb cccc dddd"

        val first = CardsGrade.placeOf(sentence = "aaaa bbbb", text = text)!!

        val second = CardsGrade.placeOf(sentence = "BBBB cccc", text = text)!!

        assertEquals(
            listOf(0.0, 0.75, null, 0.5),
            listOf(
                first.start,
                CardsGrade.coverOf(listOf(first, second)),
                CardsGrade.placeOf("eeee", text),
                CardsGrade.cutOf(text, 10)
            )
        )
    }

    @Test
    fun `a question is worded from its note in its language, and a translated one is not`() {
        val note = "Second run of the week: calves felt tight after the run, so add more calf work."

        assertEquals(
            listOf(true, false),
            listOf(
                CardsGrade.isWorded(
                    ProposedCard(
                        "What felt tight after the second run?",
                        "Calves",
                        note
                    ),
                    note
                ),
                CardsGrade.isWorded(
                    ProposedCard(
                        "Was war ein Problem nach dem Lauf und was soll geändert werden?",
                        "Enge Waden",
                        note
                    ),
                    note
                )
            )
        )
    }
}
