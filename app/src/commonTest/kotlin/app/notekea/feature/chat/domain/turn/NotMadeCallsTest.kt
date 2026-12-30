package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.context.ContextBudget
import app.notekea.feature.chat.domain.loop.MadeCalls
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.app.ShowTools
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class NotMadeCallsTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        Toolsets(mapOf(WorkKind.ASK to listOf(ShowTools.of { false }.first(), AnswerTool())))
    )

    @Test
    fun `a show that fails again and again ends the turn before its steps run out`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"open_note","note":"Nowhere"}"""
                else -> ""
            }
        }

        runTurn(
            TurnTask("open my note Nowhere"),
            VAULT,
            listOf(entry("Recipes/Arepas.md")),
            ActionContext("2026-12-19", notes = listOf("Recipes/Arepas")),
            null
        ).toList()

        val calls = engine.generated.count { it.isLoopCall() }

        assertEquals(
            true,
            calls <= MOST_CALLS,
            "$calls calls"
        )
    }

    @Test
    fun `holds that each tell something new are progress, the same call told the same again is not`() = runTest {
        val state = TurnState(
            ActionContext("2026-12-19"),
            "",
            ToolRegistry(listOf(AnswerTool())),
            ToolContext(
                VAULT,
                emptyList(),
                TurnTask("what do my notes say"),
                null
            ),
            ContextBudget(
                FakeLlmEngine(),
                8_000,
                "",
                0
            )
        )

        (1..8).forEach {
            val answer = ToolCall(AnswerTool.NAME, mapOf(AnswerTool.TEXT to "answer $it"))

            MadeCalls.notMade(answer, ToolResult("(read note $it first)"), state)
        }

        val progressed = state.repeated.size

        val same = ToolCall(AnswerTool.NAME, mapOf(AnswerTool.TEXT to "answer 1"))

        MadeCalls.notMade(same, ToolResult("(read note 1 first)"), state)

        assertEquals(listOf(0, 1), listOf(progressed, state.repeated.size))
    }

    private companion object {
        // The first call, and the six it may make again before it must stop.
        const val MOST_CALLS = 7
    }
}
