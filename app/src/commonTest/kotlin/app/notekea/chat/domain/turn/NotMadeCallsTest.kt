package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.loop.MadeCalls
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.app.ShowTools
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A call the loop does not make, made again and again (the review of 2026-12-19, L4): it counts as repeated, so the
 * turn ends as one stuck on a call made again does, not after every step.
 */
class NotMadeCallsTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine = engine,
        cache = NoteTextCache(contentStore = FakeNoteContentStore()),
        toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.ASK to listOf(ShowTools.of { false }.first(), AnswerTool())
            )
        )
    )

    @Test
    fun `a show that fails again and again ends the turn before its steps run out`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"open_note","note":"Nowhere"}"""
                else -> ""
            }
        }

        runTurn(
            task = "open my note Nowhere",
            vaultPath = VAULT,
            notes = listOf(entry(path = "Recipes/Arepas.md")),
            context = ActionContext(today = "2026-12-19", notes = listOf("Recipes/Arepas")),
            openNote = null
        ).toList()

        val calls = engine.generated.count { it.first().text.startsWith(prefix = CALLS) }

        assertEquals(
            expected = true,
            actual = calls <= MOST_CALLS,
            message = "$calls calls"
        )
    }

    @Test
    fun `holds that each tell something new are progress, the same call told the same again is not`() =
        runTest {
            val state = TurnState(
                task = "what do my notes say",
                context = ActionContext(today = "2026-12-19"),
                system = "",
                tools = ToolRegistry(tools = listOf(AnswerTool())),
                turn = TurnSetup.contextOf(
                    task = "what do my notes say",
                    vaultPath = VAULT,
                    notes = emptyList(),
                    today = "2026-12-19",
                    remembered = emptyList(),
                    openNote = null
                ),
                budget = ContextBudget(
                    llmEngine = FakeLlmEngine(),
                    tokens = 8_000,
                    fixed = "",
                    replyTokens = 0
                )
            )

            (1..8).forEach {
                val answer = ToolCall(
                    name = AnswerTool.NAME,
                    arguments = mapOf(AnswerTool.TEXT to "answer $it")
                )

                MadeCalls.notMade(call = answer, told = "(read note $it first)", state = state)
            }

            val progressed = state.repeated.size

            val same = ToolCall(
                name = AnswerTool.NAME,
                arguments = mapOf(AnswerTool.TEXT to "answer 1")
            )

            MadeCalls.notMade(call = same, told = "(read note 1 first)", state = state)

            assertEquals(
                expected = listOf(0, 1),
                actual = listOf(progressed, state.repeated.size)
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"

        // The first call, and the six it may make again before it must stop.
        const val MOST_CALLS = 7
    }
}
