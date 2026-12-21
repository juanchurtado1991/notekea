package app.notekea.chat.domain.answer

import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.turn.foundOf
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The sums an answer writes out, done again only where they are sums, on every answer the chat gives. */
class SumsCheckedTest {
    // The code review of 2026-12-01: the sum's end of a longer expression, and a range, were done again as sums.
    @Test
    fun `only a whole sum is done again, never the end of a product or a range`() {
        assertEquals(
            expected = listOf(
                "2 × 3 + 4 = 10",
                "2 * 3 + 4 = 10",
                "Chapters 3-5 = 3 chapters to read.",
                "Spent 120 - 20 = 100."
            ),
            actual = listOf(
                "2 × 3 + 4 = 10",
                "2 * 3 + 4 = 10",
                "Chapters 3-5 = 3 chapters to read.",
                "Spent 120 - 20 = 90."
            ).map { SumsChecked.corrected(text = it) }
        )
    }

    // Review 2026-12-11: a decimal with three digits after the point was read as thousands and "corrected".
    @Test
    fun `a decimal with three digits is no thousands when the sum reads it as a decimal`() {
        assertEquals(
            expected = listOf(
                "Flour: 1.250 + 0.750 = 2 kg",
                "0.5 + 0.250 = 0.75",
                "1.250 + 0.750 = 2",
                "4,500 + 300 = 4800"
            ),
            actual = listOf(
                "Flour: 1.250 + 0.750 = 2 kg",
                "0.5 + 0.250 = 0.75",
                "1.250 + 0.750 = 3",
                "4,500 + 300 = 5,000"
            ).map { SumsChecked.corrected(text = it) }
        )
    }

    // The code review of 2026-12-01: only an answer stopped by the person had its sums done again.
    @Test
    fun `an answer the loop writes has its sums done again`() = runTest {
        val engine = FakeLlmEngine()

        engine.reply = { messages ->
            val isQuestion = messages.first().text.startsWith(prefix = "Say how much")
            if (isQuestion) "{\"holds\": \"all\"}" else "The budget is 4500 + 300 = 5000 dollars."
        }

        val answer = AgentFinalAnswer(llmEngine = engine).written(
            task = "what is the budget?",
            found = foundOf("read Budget:\nRent 4500, insurance 300."),
            summary = "",
            memory = emptyList(),
            onText = {}
        )

        assertEquals(expected = "The budget is 4500 + 300 = 4800 dollars.", actual = answer.text)
    }
}
