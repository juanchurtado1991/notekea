package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.context.FakeStepMemory
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.loop.StepRecall
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.app.CalculateTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * The step's prompt shown less on purpose (`docs/agent-loop.md`, "A memory of the turn's steps"): with a memory, a long
 * result before the last three is folded to its first line, and a read made again gets it back whole, not "its result
 * is above".
 */
class FoldedStepTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val lease = RelativePath("Home/Lease.md")

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ASK to listOf(
                    ReadTool(cache),
                    CalculateTool(),
                    AnswerTool()
                )
            )
        ),
        stepMemory = FakeStepMemory(),
        wholeLast = StepRecall.WHOLE_LAST
    )

    @Test
    fun `a long old result is folded, and read again it is shown whole`() = runTest {
        val rent = "The rent is 950 euros a month. ".repeat(30)
        store.texts[lease] = "# Lease\n\n## Rent\n$rent"
        script()
        run()

        val prompts = engine
            .generated
            .filter { it.first().text.startsWith(CALLS) }
            .map { it.last().text }

        assertEquals(
            listOf(false, true, true),
            listOf(
                FOLDED in prompts[3],
                FOLDED in prompts[4],
                "its result was kept aside, so here it is whole" in prompts[5]
            )
        )
    }

    private fun script() {
        val calls = ArrayDeque(
            listOf(
                """{"tool":"read","note":"Lease"}""",
                """{"tool":"calculate","expression":"1 + 1"}""",
                """{"tool":"calculate","expression":"2 + 2"}""",
                """{"tool":"calculate","expression":"3 + 3"}""",
                """{"tool":"read","note":"Lease"}""",
                """{"tool":"answer","text":"950 euros a month."}"""
            )
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> ROUTE
                asked.startsWith(CALLS) -> calls.removeFirst()
                else -> "The rent is **11,400 euros** a year."
            }
        }
    }

    private suspend fun run() = runTurn(
        "how much is the rent a year?",
        VAULT,
        listOf(entry(lease.value)),
        ActionContext("2026-11-16", notes = listOf("Home/Lease")),
        null
    ).toList()

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ROUTE = """{"work":"ask","skill":"none"}"""
        const val FOLDED = "kept aside: recall it"
    }
}
