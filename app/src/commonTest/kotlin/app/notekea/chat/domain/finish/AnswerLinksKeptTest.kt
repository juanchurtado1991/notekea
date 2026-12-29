package app.notekea.chat.domain.finish

import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.tools.FakeTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The answer a turn ends on links only where the turn has been, whether it looked something up or not. */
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
        val end = EndAnswer(AgentFinalAnswer(engine), WebOffer({ false }, { null })).of(state, written, {})
        return (end as AgentStep.Finished).summary
    }

    // A held-out web task (2026-12-28): links seen inside the page read stood as the answer's sources.
    @Test
    fun `an answer cites the page it read, not the links seen inside it`() = runTest {
        assertEquals(
            "$SAID [garden.org]($PAGE).",
            answerOf("$SAID [roses.net](https://roses.net/prune).")
        )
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
        // More words than one stretch of a page holds.
        val APART = List(60) { "${1000 + it}" }.joinToString(" ")

        const val PAGE = "https://garden.org/a"
        const val SAID = "Climbing roses are pruned in March"
        const val MADE_UP = "https://made.up/x"
    }
}
