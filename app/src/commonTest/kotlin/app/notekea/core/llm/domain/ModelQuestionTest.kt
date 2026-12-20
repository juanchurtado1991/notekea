package app.notekea.core.llm.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ModelQuestionTest {
    private val engine = FakeLlmEngine().apply {
        reply = { "{\"a\": 1}" }
    }
    private val messages = listOf(ChatMessage(role = ChatRole.USER, text = "Which?"))

    @Test
    fun `a JSON question is written under its schema at temperature 0 unless the asker names another`() =
        runTest {
            val first = ModelQuestion.jsonOf(
                llmEngine = engine,
                messages = messages,
                maxTokens = 9,
                schema = "{}"
            )

            val second = ModelQuestion.jsonOf(
                llmEngine = engine,
                messages = messages,
                maxTokens = 9,
                schema = "{}",
                temperature = 0.7f
            )

            assertEquals(expected = "{\"a\": 1}", actual = first)
            assertEquals(expected = "{\"a\": 1}", actual = second)

            assertEquals(
                expected = listOf(
                    GenerationOptions(maxTokens = 9, temperature = 0f, jsonSchema = "{}"),
                    GenerationOptions(maxTokens = 9, temperature = 0.7f, jsonSchema = "{}")
                ),
                actual = engine.options
            )
        }

    @Test
    fun `a failed model is null to the asker, and its reason to one that tells why`() = runTest {
        engine.failure = LlmError.NoModel

        assertNull(
            actual = ModelQuestion.replyOf(
                llmEngine = engine,
                messages = messages,
                options = GenerationOptions()
            )
        )

        assertEquals(
            expected = Outcome.Failure(error = LlmError.NoModel),
            actual = ModelQuestion.outcomeOf(
                llmEngine = engine,
                messages = messages,
                options = GenerationOptions()
            )
        )
    }
}
