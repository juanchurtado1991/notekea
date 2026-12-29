package app.notekea.chat.domain.answer

import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.foundOf
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** The sums an answer writes out: the right ones are known, and none is ever written over. */
class SumsCheckedTest {
    @Test
    fun `the total of a sum is given when it is right and whole`() {
        assertEquals(
            listOf(listOf("770"), listOf("1.250"), listOf("35"), emptyList(), emptyList()),
            listOf(
                "450 + 320 = 770",
                "1.000 + 250 = 1.250",
                "35 (20 + 15)",
                "450 + 320 = 780",
                "2 × 10 + 5 = 15"
            ).map { SumsChecked.totalsIn(it) }
        )
    }

    // Review 2026-12-11: a decimal with three digits after the point was read as thousands.
    @Test
    fun `a decimal with three digits is no thousands when the sum reads it as a decimal`() {
        assertEquals(
            listOf(listOf("2"), listOf("0.75"), listOf("4,800"), listOf("4800"), listOf("0.3")),
            listOf(
                "Flour: 1.250 + 0.750 = 2 kg",
                "0.5 + 0.250 = 0.75",
                "4,500 + 300 = 4,800",
                "4,500 + 300 = 4800",
                "0.1 + 0.2 = 0.3"
            ).map { SumsChecked.totalsIn(it) }
        )
    }

    // The review of 2026-12-28: "1 200 + 300 = 1 500" came out as "1 200 + 300 = 500 500", and "2 h" as "120 h".
    @Test
    fun `a sum is given as the model wrote it, stopped by the person or not`() = runTest {
        val sums = listOf(
            "1 200 + 300 = 1 500",
            "800 + 400 = 1.2k",
            "90 + 30 = 2 h",
            "2 hours and 15 + 45 = 3 hours",
            "4500 + 300 = 5000 dollars"
        )

        val engine = FakeLlmEngine()

        val answers = sums.map { sum ->
            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith("Say how much")
                if (isQuestion) "{\"holds\": \"all\"}" else "It is $sum."
            }

            val answer = AgentFinalAnswer(llmEngine = engine).written(
                TurnTask("what is the budget?"),
                foundOf("read Budget:\nRent 4500, insurance 300."),
                "",
                emptyList(),
                {}
            )

            answer.text to AnswerCitations.of("It is $sum.", emptyList()).text
        }

        assertEquals(sums.map { "It is $it." to "It is $it." }, answers)
    }
}
