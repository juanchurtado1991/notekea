package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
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
 * The user suite of 2026-12-09: "recuerda que soy vegetariano" remembered, then answered, and the turn kept nothing.
 * A change added goes on the card, never dropped by an answer.
 */
class DroppedChangesTest {
    private val engine = FakeLlmEngine()

    private val runTurn = loopTurn(
        engine = engine,
        cache = NoteTextCache(contentStore = FakeNoteContentStore()),
        toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.ORGANIZE to listOf(ChangeTools.setProperty, ProposeTool(), AnswerTool())
            )
        )
    )

    @Test
    fun `a turn that answers after a change ends with the change on the card`() = runTest {
        val calls = ArrayDeque(elements = listOf(SET, ANSWER, ANSWER))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"organize","skill":"none"}"""
                asked.startsWith(prefix = CALLS) -> calls.removeFirstOrNull() ?: ANSWER
                else -> "Done."
            }
        }

        val last = runTurn(
            task = "set the status of Sapiens to read",
            vaultPath = VAULT,
            notes = listOf(entry(path = "Books/Sapiens.md")),
            context = ActionContext(today = "2026-12-09", notes = listOf("Books/Sapiens")),
            openNote = null
        )
            .toList()
            .last()

        assertEquals(
            expected = listOf(true, 1),
            actual = listOf(last is AgentStep.Proposed, (last as? AgentStep.Proposed)?.steps?.size)
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val SET =
            """{"tool":"set_property","notes":["Books/Sapiens"],"property":"status","value":"read"}"""
        const val ANSWER = """{"tool":"answer","text":"The status of Sapiens is now read."}"""
    }
}
