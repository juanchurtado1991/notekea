package app.notekea.chat.domain.loop.route

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.loop.ReadingReply
import app.notekea.chat.domain.skill.BuiltInSkills
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A router that fails (the review of 2026-12-19, L7): the turn is asked as a question, as when no skill is chosen,
 * and no skill's own tools are offered to it.
 */
class RouterFailureTest {
    private val engine = FakeLlmEngine()

    @Test
    fun `a router that fails or replies unread withholds every skill's tools, as no skill chosen does`() =
        runTest {
            val routes = listOf<() -> String>(
                { NO_SKILL },
                {
                    throw LlmException(error = LlmError.EngineFailed)
                },
                { "not json" }
            ).map { reply ->
                engine.reply = { messages ->
                    if (ReadingReply.ASKED in messages.first().text) ReadingReply.of() else reply()
                }

                TurnRouter(llmEngine = engine, modelJson = GhostModelJson())
                    .route(task = "what do my notes say of Rome?", skills = BuiltInSkills.all)
                    .let {
                        it.kind to it.withheld
                    }
            }

            assertEquals(
                expected = List(size = 3) { routes.first() },
                actual = routes
            )
        }

    private companion object {
        const val NO_SKILL = "{\"work\": \"ask\", \"skill\": \"none\"}"
    }
}
