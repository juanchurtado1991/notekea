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
                )
            }

            assertEquals(
                expected = listOf("The rent is 950 euros.", "The rent is 950 euros.", SUMMARY),
                actual = answers
            )
        }

    // The first batch's web 3 (2026-12-15): a recipe with its page linked in every line was cut in its third step.
    @Test
    fun `an answer from the web has room for its links`() = runTest {
        val long = "Mix the flour. ".repeat(n = 270).trim()
        engine.reply = { long }
        engine.cutsReplies = true

        val whole = listOf(true, false).map { isFromWeb ->
            val answer = finalAnswer.written(
                task = "how are they made?",
                found = listOf("read Arepas:\nMix the flour."),
                summary = SUMMARY,
                memory = emptyList(),
                onText = {},
                isFromWeb = isFromWeb
            )

            answer.length == long.length
        }

        assertEquals(
            expected = listOf(true, false),
            actual = whole
        )
    }

    @Test
    fun `an answer from what does not answer the task is the not found one, however the model would word it`() =
        runTest {
            // Asked whether it answers, the model says no; asked for the answer, it would apologize in its own words.
            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith(prefix = "Say whether")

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
            )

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

    // Suite3 26 (batch 17h, 2026-12-13): the five books read and answered, the answer from them came back NOT_FOUND.
    @Test
    fun `a not found answer from what was said to answer leaves the move's own answer`() = runTest {
        engine.reply = { messages ->
            val isQuestion = messages.first().text.startsWith(prefix = "Say whether")
            if (isQuestion) "{\"answers\": true}" else "NOT_FOUND"
        }

        val answers = listOf("Dune, by Frank Herbert, rated 5.", "").map { summary ->
            finalAnswer.written(
                task = "summarize my book notes",
                found = listOf("read Books/Dune:\nauthor: Frank Herbert\nrating: 5"),
                summary = summary,
                memory = emptyList(),
                onText = {},
                conclusion = summary.ifEmpty { "A held draft." }
            )
        }

        assertEquals(
            expected = listOf("Dune, by Frank Herbert, rated 5.", "NOT_FOUND"),
            actual = answers
        )
    }

    // Suite3 26 (batch 18w): the same answer came back as "the notes do not provide a summary of all book notes"; an
    // answer that names one gap beside what it found stands (review of 49490a03e).
    @Test
    fun `an answer from what was said to answer that says only what the notes lack leaves the move's own answer`() =
        runTest {
            val answers = listOf(LACKING, GAP).map { written ->
                engine.reply = { messages ->
                    val isQuestion = messages.first().text.startsWith(prefix = "Say whether")
                    if (isQuestion) "{\"answers\": true}" else written
                }

                finalAnswer.written(
                    task = "summarize my book notes",
                    found = listOf("read Books/Dune:\nauthor: Frank Herbert\nrating: 5"),
                    summary = "The move's own answer.",
                    memory = emptyList(),
                    onText = {}
                )
            }

            assertEquals(
                expected = listOf("The move's own answer.", GAP),
                actual = answers
            )
        }

    // Fresh web 2 (2026-12-16): "a week in April" of a trip's note was told as the best time to visit Sintra.
    @Test
    fun `an answer that says the notes lack it stands when the task is of no note`() = runTest {
        engine.reply = { messages ->
            val isQuestion = messages.first().text.startsWith(prefix = "Say whether")
            if (isQuestion) "{\"answers\": true}" else LACKING
        }

        val answers = listOf(true, false).map { isOfNoNote ->
            finalAnswer.written(
                task = "when is the best time to visit Sintra?",
                found = listOf("read Trip to Lisbon:\nA week in April. A day in Sintra."),
                summary = "The best time is April, as Trip to Lisbon says.",
                memory = emptyList(),
                onText = {},
                isOfNoNote = isOfNoNote
            )
        }

        assertEquals(
            expected = listOf(LACKING, "The best time is April, as Trip to Lisbon says."),
            actual = answers
        )
    }

    private companion object {
        const val SUMMARY = "The summary."
        const val DUNE = "Dune, by Frank Herbert, rated 5."
        const val GAP = "$DUNE The notes do not say when you read it."
        const val LACKING = "The notes do not provide a summary of all book notes."
    }
}
