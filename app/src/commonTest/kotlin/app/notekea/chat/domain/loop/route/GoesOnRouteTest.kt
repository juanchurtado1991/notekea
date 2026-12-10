package app.notekea.chat.domain.loop.route

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.plan.PastedText
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The held-out suites of 2026-12-10: a question, then "créala como nota en Meetings", was routed as the question again.
 * The router is told what a request that goes on with an earlier one asks: the whole, its last part too.
 */
class GoesOnRouteTest {
    @Test
    fun `the router is told that a request going on with an earlier one is the whole of it`() =
        runTest {
            val engine = FakeLlmEngine()
            engine.reply = { "{\"work\": \"write\", \"skill\": \"none\"}" }

            TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
                task = "q decisiones se tomaron en octubre?${PastedText.GOES_ON}creala como nota en Meetings",
                skills = emptyList()
            )

            val told = engine
                .generated
                .map { it.first().text }
                .first {
                    "how a request" in it
                }

            assertTrue(actual = "after \"${PastedText.GOES_ON.trim()}\"" in told)
        }
}
