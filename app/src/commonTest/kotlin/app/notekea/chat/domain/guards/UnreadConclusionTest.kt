package app.notekea.chat.domain.guards

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.TurnSetup
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.foundOf
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

/** What an unread conclusion costs: only the notes a call names are checked line by line against those read. */
class UnreadConclusionTest {
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    @Test
    fun `an answer naming no note of a large vault is checked without a regex a line for every note`() {
        val notes = (1..NOTES).map { entry(path = "Clients/Client number $it.md") }

        val turn = TurnSetup.contextOf(
            task = TASK,
            vaultPath = VAULT,
            notes = notes,
            today = "2026-12-01",
            remembered = emptyList(),
            openNote = null
        )

        val state = TurnState(
            task = TASK,
            context = ActionContext(today = "2026-12-01"),
            system = "",
            tools = ToolRegistry(tools = listOf(ReadTool(noteTextCache = cache), AnswerTool())),
            turn = turn,
            budget = ContextBudget(
                llmEngine = FakeLlmEngine(),
                tokens = TOKENS,
                fixed = "",
                replyTokens = 0
            )
        )

        turn.reads.add(note = RelativePath(value = "Studio/Suppliers.md"))
        state.foundAt["${ReadTool.NAME}:Studio/Suppliers"] = 0
        state.found += foundOf((1..LINES).joinToString(separator = "\n") { "- BL-$it: 1,350 pending" })

        val call = ToolCall(
            name = AnswerTool.NAME,
            arguments = mapOf(AnswerTool.TEXT to "1,350 is pending.")
        )

        val (read, took) = measureTimedValue { UnreadConclusion.readOf(call = call, state = state) }

        assertEquals(
            expected = listOf(null, true),
            actual = listOf(read, took < 1.seconds)
        )
    }

    @Test
    fun `a template named unread asks no read, another note named in lower case does`() {
        val notes = listOf(
            entry(path = "Templates/Meeting.md"),
            entry(path = "Projects/Garden.md")
        )

        val state = stateOf(notes = notes)

        val reads = listOf(
            "The 2026-10-24 Budget meeting note says the kitchen waits.",
            "The garden plan waits."
        ).map { readOf(state = state, answer = it) }

        assertEquals(
            expected = listOf(null, "Projects/Garden"),
            actual = reads
        )
    }

    // The note the loop reads before [answer], if any.
    private fun readOf(state: TurnState, answer: String): String? {
        val call = ToolCall(
            name = AnswerTool.NAME,
            arguments = mapOf(AnswerTool.TEXT to answer)
        )

        return UnreadConclusion
            .readOf(call = call, state = state)
            ?.call
            ?.arguments
            ?.get(ReadTool.NOTE)
    }

    private fun stateOf(notes: List<NoteEntry>): TurnState {
        val turn = TurnSetup.contextOf(
            task = TASK,
            vaultPath = VAULT,
            notes = notes,
            today = "2026-12-01",
            remembered = emptyList(),
            openNote = null
        )

        return TurnState(
            task = TASK,
            context = ActionContext(today = "2026-12-01"),
            system = "",
            tools = ToolRegistry(tools = listOf(ReadTool(noteTextCache = cache), AnswerTool())),
            turn = turn,
            budget = ContextBudget(
                llmEngine = FakeLlmEngine(),
                tokens = TOKENS,
                fixed = "",
                replyTokens = 0
            )
        )
    }

    private companion object {
        const val TASK = "how much is pending with suppliers?"
        const val NOTES = 2_000
        const val LINES = 1_000
        const val TOKENS = 8_000
    }
}
