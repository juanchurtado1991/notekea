package app.notekea.feature.chat.domain.understand

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.llm.domain.LlmException
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.skill.BuiltInSkills
import app.notekea.feature.chat.domain.turn.ReadingReply
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class RouterFailureTest {
    private val engine = FakeLlmEngine()

    @Test
    fun `a router that fails or replies unread withholds every skill's tools, as no skill chosen does`() = runTest {
        val routes = listOf<() -> String>(
            { NO_SKILL },
            {
                throw LlmException(LlmError.EngineFailed)
            },
            { "not json" }
        ).map { reply ->
            engine.reply = { messages ->
                if (ReadingReply.ASKED in messages.first().text) ReadingReply.of() else reply()
            }

            TurnRouter(llmEngine = engine, modelJson = GhostModelJson())
                .route(task = TurnTask("what do my notes say of Rome?"), skills = BuiltInSkills.all)
                .let {
                    it.kind to it.withheld
                }
        }

        assertEquals(List(3) { routes.first() }, routes)
    }

    private companion object {
        const val NO_SKILL = "{\"work\": \"ask\", \"skill\": \"none\"}"
    }
}
