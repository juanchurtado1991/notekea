package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The card of a task whose day the request does not name, once its note is read. */
class UnaskedDueTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val trip = RelativePath("Viagem.md")

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(mapOf(WorkKind.ORGANIZE to listOf(ReadTool(cache), ChangeTools.addTask, ProposeTool())))
    )

    // The due day on the card, and what it says was left out, with the note writing [text].
    private suspend fun cardOf(text: String): List<Any?> {
        store.texts[trip] = text
        val calls = ArrayDeque(listOf(READ, ADD))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.of(AskedChange.ADD_TASK)
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Pronto."
            }
        }

        val card = runTurn(
            TurnTask("adiciona à viagem a tarefa de reservar o barco"),
            VAULT,
            listOf(entry(trip.value)),
            ActionContext("2026-12-27", notes = listOf("Viagem")),
            null
        ).toList()
            .last() as AgentStep.Proposed

        return listOf(card.steps.single().due, card.leftOut)
    }

    @Test
    fun `a day of the note that is not the task's is left out and told`() = runTest {
        assertEquals(
            listOf(null, ActionProblem.DayUnasked(listOf(DAY))),
            cardOf("Partida: $DAY\n\nLevar botas.")
        )
    }

    @Test
    fun `the day the task's line writes is on the card, and nothing is told`() = runTest {
        assertEquals(
            listOf(DAY, null),
            cardOf("Partida: 2027-05-01\n\nAté $DAY é preciso reservar o barco.")
        )
    }

    private companion object {
        const val DAY = "2027-05-08"
        const val READ = """{"tool":"read","note":"Viagem"}"""
        const val ADD = """{"tool":"add_task","note":"Viagem","text":"reservar o barco","due":"$DAY"}"""
        const val PROPOSE = """{"tool":"propose","summary":""}"""
    }
}
