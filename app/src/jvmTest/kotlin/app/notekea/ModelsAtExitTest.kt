package app.notekea

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.platform.data.JvmAppDispatchers
import app.notekea.feature.ai.data.LlamaLlmEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ModelsAtExitTest {
    private val engine = LlamaLlmEngine(
        { Outcome.Failure(LlmError.NoModel) },
        System.getProperty("java.io.tmpdir"),
        JvmAppDispatchers()
    )

    @Test
    fun `models nobody uses leave at once with no halt, and the closed engine refuses a new reply`() = runTest {
        var halts = 0

        ModelsAtExit.release(
            engine,
            null,
            null,
            1.seconds,
            {
                halts++
            }
        )

        assertFailsWith<LlmException> {
            engine
                .generate(listOf(ChatMessage(ChatRole.USER, "hello")))
                .toList()
        }

        assertEquals(listOf<Any>(0, false), listOf(halts, engine.isLoaded))
    }
}
