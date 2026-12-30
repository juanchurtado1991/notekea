package app.notekea.feature.chat.domain.finish

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.guards.RulesOfApp
import app.notekea.feature.chat.domain.tools.FakeTool
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.writing.ReadPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class AnswerLinksKeptTest {
    private val fetch = FetchTool({ Outcome.Success("") }, pagePassagesOf(FakeLlmEngine()))

    private val tasks = FakeTool("tasks", "the tasks of the notes")

    private suspend fun answerOf(written: String, found: List<Found> = emptyList()): String {
        val state = RulesOfApp.stateOf("when are roses pruned?", listOf(fetch, tasks))
        state.turn.web.keep(
            ReadPage(PAGE, "$SAID, before the buds open.\n$APART\nMore at [Roses](https://roses.net/prune).")
        )
        state.found += found
        val engine = FakeLlmEngine().apply { reply = { written } }
        val finalAnswer = AgentFinalAnswer(engine, GhostModelJson())
        val end = EndAnswer(finalAnswer, WebOffer({ false }, { null })).of(state, written, {})
        return (end as AgentStep.Finished).summary
    }

    @Test
    fun `an answer cites the page it read, not the links seen inside it`() = runTest {
        assertEquals("$SAID [garden.org]($PAGE).", answerOf("$SAID [roses.net](https://roses.net/prune)."))
    }

    @Test
    fun `an address the model gave a tool is not known for it, and one a list of the notes shows is`() = runTest {
        val shop = "https://roses.shop/list"

        val found = listOf(
            Found("fetch \"$MADE_UP\": refused", FoundOrigin.RESULT, ToolCall(FetchTool.NAME, emptyMap())),
            Found("- [ ] Buy roses at $shop", FoundOrigin.RESULT, ToolCall(tasks.name, emptyMap()))
        )

        assertEquals(
            listOf("They are pruned in March guide.", "You buy them at [roses.shop]($shop)."),
            listOf(
                "They are pruned in March [guide]($MADE_UP).",
                "You buy them at [roses.shop]($shop)."
            ).map { answerOf(it, found) }
        )
    }

    private companion object {
        val APART = List(60) { "${1000 + it}" }.joinToString(" ")

        const val PAGE = "https://garden.org/a"
        const val SAID = "Climbing roses are pruned in March"
        const val MADE_UP = "https://made.up/x"
    }
}
