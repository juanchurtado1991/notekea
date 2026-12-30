package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.turn.loopTurn
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class SecondNewNoteTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(FakeNoteContentStore())

    private suspend fun proposedOf(count: FrameCount, calls: List<String>): List<String?> {
        val queue = ArrayDeque(calls)

        engine.reply = { messages ->
            when {
                messages.first().text.startsWith(ROUTER_PROMPT) -> {
                    ROUTE
                }

                messages.isLoopCall() -> {
                    queue.removeFirstOrNull() ?: PROPOSE
                }

                else -> {
                    "Done."
                }
            }
        }

        val frame = TaskFrame(
            emptyList(),
            count,
            emptyList(),
            "a call with Marta"
        )

        val end = loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ChangeTools.createNote, ProposeTool()))),
            frames = FrameSource { _, _, _, _, _, _, _, _ -> frame }
        )(
            TurnTask("new meeting note for a call with Marta, use my meeting template"),
            VAULT,
            listOf(entry("Templates/Meeting.md")),
            ActionContext("2026-12-12", notes = listOf("Templates/Meeting")),
            null
        ).toList().last()

        return (end as AgentStep.Proposed).steps.map { it.title }
    }

    @Test
    fun `a second new note is held once when the frame is of one thing or none, so the first is titled again`() =
        runTest {
            val first = createOf("Sidebar call")
            val calls = listOf(first, createOf("Call with Marta"))
            val again = calls + first
            val twice = calls + calls.last()

            assertEquals(
                listOf(
                    listOf("Sidebar call"),
                    listOf("Sidebar call"),
                    listOf("Sidebar call", "Call with Marta"),
                    listOf("Sidebar call", "Call with Marta")
                ),
                listOf(
                    proposedOf(FrameCount.ONE, again),
                    proposedOf(FrameCount.NONE, again),
                    proposedOf(FrameCount.ONE, twice),
                    proposedOf(FrameCount.SEVERAL, calls)
                )
            )
        }

    private fun createOf(title: String): String =
        """{"tool":"create_note","title":"$title","template":"Templates/Meeting"}"""

    private companion object {
        val ROUTE = RouteReply.of("organize")
        const val PROPOSE = """{"tool":"propose","summary":"Done."}"""
    }
}
