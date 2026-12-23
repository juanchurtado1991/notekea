package app.notekea.core.llm.domain

import app.notekea.core.domain.Outcome
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals

/** A long text in a prompt: as it is when it fits, cut to the room left when it does not. */
class LongTextTest {
    private val engine = FakeLlmEngine().apply {
        isBounded = true
        reply = { "done" }
        readiness = Outcome.Success(LlmModelInfo(contextTokens = 1_000))
    }

    private suspend fun given(prompt: String, long: String?): String = withContext(LongText.of(long)) {
        ReplyText.of(engine, listOf(ChatMessage(ChatRole.USER, prompt)), GenerationOptions(maxTokens = 100))
        engine.generated
            .last()
            .single()
            .text
    }

    @Test
    fun `it is cut only in a prompt it does not fit, and the rest is kept`() = runTest {
        val long = "word ".repeat(1_000).trim()
        val short = "word ".repeat(400).trim()
        val cut = given("Request: $long\n\nNotes: all of them", long)

        assertEquals(
            listOf(true, true, "Request: $short", "Request: hi"),
            listOf(
                cut.startsWith("Request: word word"),
                cut.endsWith("${LongText.CUT}\n\nNotes: all of them"),
                given("Request: $short", short),
                given("Request: hi", long)
            )
        )
    }

    @Test
    fun `with none, a prompt too long is left as it is`() = runTest {
        engine.isBounded = false
        val prompt = "word ".repeat(1_000)
        assertEquals(prompt, given(prompt, null))
    }
}
