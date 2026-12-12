package app.notekea.chat.domain.agent

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * An answer that lost the dates and figures its conclusion drafted from what was found is written again once (batch
 * 13, 2026-12-12: "tengo algo pendiente con fecha?" drafted two overdue tasks, answered "none").
 */
class AnswerFactsTest {
    private val found = listOf(
        "tasks:\n- \"Projects/Notekea launch\" Write the announcement 2026-10-30 (overdue)\n" +
            "- \"Projects/Trip to Lisbon\" Book the flights (overdue, due 2026-11-20)"
    )

    private val conclusion =
        "Two dated tasks, both overdue: Write the announcement 2026-10-30, Book the flights 2026-11-20. The trip " +
            "is in 2027 and lasts 7 days."

    @Test
    fun `the dates and figures drafted and found, missing from the answer, are lost, and no others`() {
        assertEquals(
            expected = listOf(listOf("2026-11-20"), emptyList()),
            actual = listOf(
                AnswerFacts.lost(conclusion, found, "Write the announcement 2026-10-30 is overdue."),
                AnswerFacts.lost(conclusion, found, "Overdue: 2026-10-30 and 2026-11-20.")
            )
        )
    }

    @Test
    fun `an answer that lost a drafted date is written again once, with it`() = runTest {
        val engine = FakeLlmEngine()
        val asked = mutableListOf<String>()

        engine.reply = { messages ->
            val last = messages.last().text
            asked += last.take(n = AGAIN.length)

            when {
                messages.first().text.startsWith(prefix = "Say whether") -> "{\"answers\": true}"
                last.startsWith(prefix = AGAIN) -> "Overdue: Write the announcement (2026-10-30), Book the flights (2026-11-20)."
                else -> "No task is dated."
            }
        }

        val answer = AgentFinalAnswer(llmEngine = engine).written(
            task = "tengo algo pendiente con fecha?",
            found = found,
            summary = conclusion,
            memory = emptyList(),
            onText = {}
        )

        assertEquals(
            expected = listOf(
                "Overdue: Write the announcement (2026-10-30), Book the flights (2026-11-20).",
                1
            ),
            actual = listOf(answer, asked.count { it == AGAIN })
        )
    }

    private companion object {
        const val AGAIN = "Your answer left out"
    }
}
