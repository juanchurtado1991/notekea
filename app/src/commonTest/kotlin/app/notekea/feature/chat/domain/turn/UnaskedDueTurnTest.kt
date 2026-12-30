package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.ChatExchange
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.understand.AskedChange
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class UnaskedDueTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val trip = RelativePath("Viagem.md")

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(WorkKind.ORGANIZE to listOf(ReadTool(cache), ChangeTools.addTask, ChangeTools.link, ProposeTool()))
        )
    )

    private suspend fun cardOf(
        text: String,
        changes: List<String> = listOf(ADD),
        task: String = "adiciona à viagem a tarefa de reservar o barco",
        read: String = ReadingReply.of(AskedChange.ADD_TASK)
    ): List<Any?> {
        store.texts[trip] = text
        val calls = ArrayDeque(listOf(READ) + changes)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> read
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: PROPOSE
                else -> "Pronto."
            }
        }

        val card = runTurn(
            TurnTask(task),
            VAULT,
            listOf(entry(trip.value)),
            ActionContext(TODAY, notes = listOf("Viagem")),
            null
        ).toList()
            .last() as AgentStep.Proposed

        return listOf(card.steps.single().due, card.leftOut)
    }

    private suspend fun turnOf(task: String, day: String, earlier: List<ChatExchange>): AgentStep.Proposed {
        store.texts[trip] = "Levar botas."
        val add = """{"tool":"add_task","note":"Viagem","text":"reservar o barco","due":"$day"}"""
        val calls = ArrayDeque(listOf(READ, add, add))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.of(AskedChange.ADD_TASK)
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: proposed("Tarefa para $day.")
                else -> "Pronto."
            }
        }

        return runTurn(
            TurnTask(task),
            VAULT,
            listOf(entry(trip.value)),
            ActionContext(TODAY, notes = listOf("Viagem"), history = earlier),
            null
        ).toList()
            .last() as AgentStep.Proposed
    }

    @Test
    fun `a day the chat made up is in no card, though its answer before said it`() = runTest {
        val days = listOf(TODAY, DAY).map { day ->
            val request = "adiciona à viagem a tarefa de reservar o barco"
            val first = turnOf(request, day, emptyList())
            val said = ChatExchange(request, "Tarefa: reservar o barco para $day.")
            val second = turnOf("na viagem de barco", day, listOf(said))

            listOf(first, second).map { it.steps.single().due }
        }

        assertEquals(List(2) { listOf(null, null) }, days)
    }

    @Test
    fun `the model is told that the task has no day, and is not told the day again`() = runTest {
        turnOf("adiciona à viagem a tarefa de reservar o barco", TODAY, emptyList())

        val told = engine.generated
            .last { it.isLoopCall() }
            .last()
            .text

        assertEquals(
            listOf(true, true, false),
            listOf(
                "It has no due day" in told,
                "add_task Viagem, reservar o barco is in the proposal: it was again" in told,
                "reservar o barco, $TODAY" in told
            )
        )
    }

    @Test
    fun `the day the person gave in an earlier message is on the card`() = runTest {
        val said = ChatExchange("tenho de reservar o barco até $DAY", "Entendido.")
        assertEquals(DAY, turnOf("adiciona isso à viagem", DAY, listOf(said)).steps.single().due)
    }

    @Test
    fun `a day of the note that is not the task's is left out and told`() = runTest {
        assertEquals(
            listOf(null, listOf(ActionProblem.DayUnasked(listOf(DAY)))),
            cardOf("Partida: $DAY\n\nLevar botas.")
        )
    }

    @Test
    fun `the day the task's line writes is on the card, and nothing is told`() = runTest {
        assertEquals(
            listOf(DAY, emptyList<ActionProblem>()),
            cardOf("Partida: 2027-05-01\n\nAté $DAY é preciso reservar o barco.")
        )
    }

    @Test
    fun `a day left out is told beside a change left out`() = runTest {
        val link = """{"tool":"link","note":"Viagem","target":"Viagem"}"""

        assertEquals(
            listOf(null, listOf(ActionProblem.LinkToItself, ActionProblem.DayUnasked(listOf(DAY)))),
            cardOf(
                "Partida: $DAY",
                listOf(ADD, link),
                "adiciona à viagem a tarefa de reservar o barco e liga a nota",
                ReadingReply.of(AskedChange.ADD_TASK, AskedChange.LINK)
            )
        )
    }

    @Test
    fun `the day of each task is on the card when the request gives two`() = runTest {
        val task = "adiciona à viagem: reservar o barco até 8 de maio, ligar à Ana em 9 de maio"
        val read = ReadingReply.of(AskedChange.ADD_TASK, time = "8 de maio, 9 de maio")

        assertEquals(listOf(DAY, emptyList<ActionProblem>()), cardOf("Levar botas.", task = task, read = read))
    }

    @Test
    fun `an hour the task does not keep is told, one its text writes or a day alone is not`() = runTest {
        suspend fun toldOf(time: String, text: String = "reservar o barco") = cardOf(
            "Levar botas.",
            List(2) { taskOf(text) },
            "adiciona à viagem: $text $time",
            ReadingReply.of(AskedChange.ADD_TASK, time = time)
        ).last()

        assertEquals(
            listOf(
                listOf(ActionProblem.HourUnkept("may 8 at 5")),
                listOf(ActionProblem.HourUnkept("el 8 de mayo a las 17:30")),
                listOf(ActionProblem.HourUnkept("8 de maio, 17:30")),
                emptyList(),
                emptyList(),
                emptyList()
            ),
            listOf(
                toldOf("May 8 at 5"),
                toldOf("el 8 de mayo a las 17:30"),
                toldOf("8 de maio, 17:30"),
                toldOf("May 8 at 5", "barco das 5"),
                toldOf("May 8"),
                toldOf("el sábado 8")
            )
        )
    }

    @Test
    fun `a reminder is a task that writes its hour, and the card says nothing will alert`() = runTest {
        suspend fun cardOf(vararg texts: String, change: AskedChange = AskedChange.REMINDER) = cardOf(
            "Levar botas.",
            texts.map { taskOf(it) },
            "lembra-me de reservar o barco, May 8 at 5",
            ReadingReply.of(change, time = "May 8 at 5")
        )

        assertEquals(
            listOf(listOf(DAY, listOf(ActionProblem.NoReminders)), listOf(DAY, emptyList<ActionProblem>())),
            listOf(
                cardOf("reservar o barco", "reservar o barco (at 5)"),
                cardOf("reservar o barco", "reservar o barco (at 5)", change = AskedChange.ADD_TASK)
            )
        )
    }

    private fun taskOf(text: String): String = """{"tool":"add_task","note":"Viagem","text":"$text","due":"$DAY"}"""

    private companion object {
        const val TODAY = "2026-12-27"
        const val DAY = "2027-05-08"
        const val READ = """{"tool":"read","note":"Viagem"}"""
        const val ADD = """{"tool":"add_task","note":"Viagem","text":"reservar o barco","due":"$DAY"}"""

        fun proposed(summary: String) = """{"tool":"propose","summary":"$summary"}"""

        const val PROPOSE = """{"tool":"propose","summary":""}"""
    }
}
