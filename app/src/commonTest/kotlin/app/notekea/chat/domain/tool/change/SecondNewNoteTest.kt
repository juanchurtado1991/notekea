package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.loopTurn
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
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
 * A second new note where the task means one is held once, the first named (suite3 2, batch 13, 2026-12-12: "Meeting:
 * Call with Marta" and "Call with Marta" were both made for one meeting note).
 */
class SecondNewNoteTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    // The model makes [calls] in order, then proposes; the titles of the new notes the turn proposes.
    private suspend fun proposedOf(count: FrameCount, calls: List<String>): List<String?> {
        val queue = ArrayDeque(elements = calls)

        engine.reply = { messages ->
            when {
                messages.first().text.startsWith(prefix = "You say how a request") -> {
                    ROUTE
                }

                messages.first().text.startsWith(prefix = CALLS) -> {
                    queue.removeFirstOrNull() ?: PROPOSE
                }

                else -> {
                    "Done."
                }
            }
        }

        val frame = TaskFrame(
            targets = emptyList(),
            count = count,
            candidates = emptyList(),
            words = "a call with Marta"
        )

        val end = loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                byKind = mapOf(WorkKind.ORGANIZE to listOf(ChangeTools.createNote, ProposeTool()))
            ),
            frames = FrameSource { _, _, _, _, _, _, _ -> frame }
        )(
            task = "new meeting note for a call with Marta, use my meeting template",
            vaultPath = VAULT,
            notes = listOf(entry(path = "Templates/Meeting.md")),
            context = ActionContext(today = "2026-12-12", notes = listOf("Templates/Meeting")),
            openNote = null
        ).toList().last()

        return (end as AgentStep.Proposed).steps.map { it.title }
    }

    @Test
    fun `a second new note is held once when the frame is of one thing or none, so the first is titled again`() =
        runTest {
            val first = createOf(title = "Sidebar call")
            val calls = listOf(first, createOf(title = "Call with Marta"))
            val again = calls + first
            val twice = calls + calls.last()

            assertEquals(
                expected = listOf(
                    listOf("Sidebar call"),
                    listOf("Sidebar call"),
                    listOf("Sidebar call", "Call with Marta"),
                    listOf("Sidebar call", "Call with Marta")
                ),
                actual = listOf(
                    proposedOf(count = FrameCount.ONE, calls = again),
                    proposedOf(count = FrameCount.NONE, calls = again),
                    proposedOf(count = FrameCount.ONE, calls = twice),
                    proposedOf(count = FrameCount.SEVERAL, calls = calls)
                )
            )
        }

    private fun createOf(title: String): String =
        """{"tool":"create_note","title":"$title","template":"Templates/Meeting"}"""

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ROUTE = """{"work":"organize","skill":"none"}"""
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
    }
}
