package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class DroppedChangesTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine,
        NoteTextCache(FakeNoteContentStore()),
        Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ChangeTools.setProperty, ProposeTool(), AnswerTool())))
    )

    @Test
    fun `a turn that answers after a change ends with the change on the card`() = runTest {
        val calls = ArrayDeque(listOf(SET, ANSWER, ANSWER))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: ANSWER
                else -> "Done."
            }
        }

        val last = runTurn(
            TurnTask("set the status of Sapiens to read"),
            VAULT,
            listOf(entry("Books/Sapiens.md")),
            ActionContext("2026-12-09", notes = listOf("Books/Sapiens")),
            null
        ).toList()
            .last()

        assertEquals(listOf(true, 1), listOf(last is AgentStep.Proposed, (last as? AgentStep.Proposed)?.steps?.size))
    }

    private companion object {
        const val SET = """{"tool":"set_property","notes":["Books/Sapiens"],"property":"status","value":"read"}"""
        const val ANSWER = """{"tool":"answer","text":"The status of Sapiens is now read."}"""
    }
}
