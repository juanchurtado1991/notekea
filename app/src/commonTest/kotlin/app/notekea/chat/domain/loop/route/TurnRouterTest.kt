package app.notekea.chat.domain.loop.route

import app.notekea.chat.data.GhostModelJson
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/** How a request is routed: its kind of work, and whether it needs the web. */
class TurnRouterTest {
    private val engine = FakeLlmEngine()

    @Test
    fun `the web question's reply is read whole, written a field a line as the model writes it`() =
        runTest {
            // Spaces and line breaks are tokens too: one a character, at worst.
            engine.cutsReplies = true
            engine.tokensOf = { it.length }

            engine.reply = { messages ->
                if ("needs the web" in messages.first().text) WEB_YES else ASK
            }

            val route = TurnRouter(llmEngine = engine, modelJson = GhostModelJson()).route(
                task = "¿En qué estadio se jugó la final de la Eurocopa 2024?",
                skills = emptyList()
            )

            assertTrue(actual = route.isWeb)
        }

    private companion object {
        const val WEB_YES = "{\n  \"web\": \"yes\"\n}"
        const val ASK = "{\"work\": \"ask\", \"skill\": \"none\"}"
    }
}
