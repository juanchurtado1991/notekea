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
    private val messages = listOf(ChatMessage(ChatRole.USER, "Which?"))

    @Test
    fun `a JSON question is written under its schema at temperature 0 unless the asker names another`() = runTest {
        val first = ModelQuestion.jsonOf(
            engine,
            messages,
            9,
            "{}"
        )

        val second = ModelQuestion.jsonOf(
            engine,
            messages,
            9,
            "{}",
            0.7f
        )

        assertEquals("{\"a\": 1}", first)
        assertEquals("{\"a\": 1}", second)

        assertEquals(
            listOf(
                GenerationOptions(9, 0f, jsonSchema = "{}"),
                GenerationOptions(9, 0.7f, jsonSchema = "{}")
            ),
            engine.options
        )
    }

    @Test
    fun `a failed model is null to the asker, and its reason to one that tells why`() = runTest {
        engine.failure = LlmError.NoModel

        assertNull(
            ModelQuestion.replyOf(
                engine,
                messages,
                GenerationOptions()
            )
        )

        assertEquals(
            Outcome.Failure(LlmError.NoModel),
            ModelQuestion.outcomeOf(
                engine,
                messages,
                GenerationOptions()
            )
        )
    }
}
