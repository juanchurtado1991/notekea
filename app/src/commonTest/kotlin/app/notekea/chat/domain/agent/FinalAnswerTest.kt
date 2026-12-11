package app.notekea.chat.domain.agent

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What the answer is written from (the bug hunt of 2026-11-17, L7): every entry that began with "(" was dropped,
 * also what the budget kept aside of the dropped results and a result shown again, so the answer had nothing.
 */
class FinalAnswerTest {
    private val engine = FakeLlmEngine()
    private val finalAnswer = AgentFinalAnswer(llmEngine = engine)

    @Test
    fun `what the budget kept aside and a result shown again are answered from, the loop's own lines are not`() =
        runTest {
            engine.reply = { "The rent is 950 euros." }

            val kept = ContextBudget.RECALLED + "From step 1, read Lease:\nThe rent is 950 euros."
            val again = AgentFinalAnswer.SHOWN_AGAIN + "read Lease:\nThe rent is 950 euros."
            val above = "(read Lease again: its result is above.)"

            val answers = listOf(kept, again, above).map {
                finalAnswer.written(
                    task = "how much is the rent?",
                    found = listOf(it),
                    summary = SUMMARY,
                    memory = emptyList(),
                    onText = {}
                ).text
            }

            assertEquals(
                expected = listOf("The rent is 950 euros.", "The rent is 950 euros.", SUMMARY),
                actual = answers
            )
        }

    @Test
    fun `an answer from what does not answer the task is the not found one, however the model would word it`() =
        runTest {
            // Asked whether it answers, the model says no; asked for the answer, it would apologize in its own words.
            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith(prefix = "Say how much")

                if (isQuestion) {
                    "{\"answers\": false}"
                } else {
                    "Lo siento, pero no encuentro información en tus notas."
                }
            }

            val answer = finalAnswer.written(
                task = "¿En qué Juegos Olímpicos debutó el triatlón?",
                found = listOf("read Carrera/Mi primer triatlón:\nNadé 750 m en 16 minutos."),
                summary = SUMMARY,
                memory = emptyList(),
                onText = {}
            ).text

            assertEquals(expected = "", actual = answer)
        }

    // A conclusion the found text backs, such as why a change cannot be made, is weighed too (the code review of
    // 2026-12-01).
    @Test
    fun `whether what was found answers is asked with the loop's conclusion`() = runTest {
        engine.reply = { "{\"answers\": true}" }

        finalAnswer.written(
            task = "move the lease to Archive",
            found = listOf("read Lease:\nThe rent is 950 euros."),
            summary = "There is no Archive folder, so the lease cannot be moved.",
            memory = emptyList(),
            onText = {}
        )

        val asked = engine.generated.first().joinToString(separator = "\n") { it.text }

        assertEquals(
            expected = true,
            actual = "There is no Archive folder" in asked
        )
    }

    // The developer, 2026-12-10: the web is offered under an answer only when the notes lack part of what was asked.
    @Test
    fun `an answer is whole only when what was found answers all the task asks`() = runTest {
        val covered = listOf("whole", "part").map { how ->
            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith(prefix = "Say how much")
                if (isQuestion) "{\"answers\": \"$how\"}" else "The rent is 950 euros."
            }

            finalAnswer.written(
                task = "how much is the rent?",
                found = listOf("read Lease:\nThe rent is 950 euros."),
                summary = SUMMARY,
                memory = emptyList(),
                onText = {}
            ).isWhole
        }

        assertEquals(
            expected = listOf(true, false),
            actual = covered
        )
    }

    private companion object {
        const val SUMMARY = "The summary."
    }
}
