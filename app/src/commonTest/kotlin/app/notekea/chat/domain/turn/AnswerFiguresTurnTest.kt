package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.app.TallyTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A total no one worked out is held back twice when the model concludes it, and left out when it is only added. */
class AnswerFiguresTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val costs = RelativePath("Umbau.md")

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(mapOf(WorkKind.ASK to listOf(ReadTool(cache), TallyTool(cache), AnswerTool())))
    )

    private suspend fun answerOf(
        task: String,
        calls: List<String>,
        written: (List<ChatMessage>) -> String
    ): String = endOf(task, calls, written).summary

    // The end of the turn on [task] whose model makes [calls], then writes what [written] gives for its messages.
    private suspend fun endOf(
        task: String,
        calls: List<String>,
        written: (List<ChatMessage>) -> String
    ): AgentStep.Finished {
        store.texts[costs] = "| Raum | Plan | Kosten |\n|---|---|---|\n| Bad | 3200 | 140 |\n| Garten | 450 | 230 |"
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.of()
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> left.removeFirst()
                else -> written(messages)
            }
        }

        val end = runTurn(
            TurnTask(task),
            VAULT,
            listOf(entry(costs.value)),
            ActionContext("2026-12-27", notes = listOf("Umbau")),
            null
        ).toList()
            .last()

        return end as AgentStep.Finished
    }

    @Test
    fun `a total the final answer adds to a conclusion that has none made up is not given`() = runTest {
        val answer = answerOf(
            "und wie viel war insgesamt geplant?",
            listOf(READ, PLANNED, """{"tool":"answer","text":"Geplant waren insgesamt 3650."}""")
        ) { "Ausgegeben sind 470 (140 und 230) von geplanten 3650." }

        assertEquals("Geplant waren insgesamt 3650.", answer)
    }

    @Test
    fun `a total concluded with nothing worked out is held back, and the one a tool gives is answered`() = runTest {
        val answer = answerOf(
            "põe um total na tabela",
            listOf(
                READ,
                """{"tool":"answer","text":"Gastaste 470 no total."}""",
                SPENT,
                """{"tool":"answer","text":"Gastaste 370 no total."}"""
            )
        ) { messages -> if ("tally sum of 2: 370" in messages.last().text) "São 370." else "São 470." }

        val told = engine.generated
            .filter { it.isLoopCall() }
            .count { call -> call.any { "the answer says 470, which no tool gave" in it.text } }

        assertEquals(listOf<Any>("São 370.", true), listOf(answer, told > 0))
    }

    // The final review (2026-12-28): held twice, the same total was then told as any other fact.
    @Test
    fun `a total given again after its holds is told as one nothing backs, a figure of the notes is not`() = runTest {
        val said = """{"tool":"answer","text":"Foram gastos 470 no total."}"""

        val ends = listOf(
            endOf("quanto gastei na obra?", listOf(READ, said, said, said)) { "Foram gastos 470 no total." },
            endOf(
                "quanto custou o Garten?",
                listOf(READ, """{"tool":"answer","text":"O Garten custou 230."}""")
            ) { "O Garten custou 230." }
        )

        assertEquals(listOf(listOf("470"), emptyList()), ends.map { it.unbacked })
    }

    private companion object {
        const val READ = """{"tool":"read","note":"Umbau"}"""

        const val PLANNED = """{"tool":"tally","why":"planned","how":"sum",""" +
            """"items":["3200 | Bad","450 | Garten"],"left_out":[]}"""

        const val SPENT = """{"tool":"tally","why":"spent","how":"sum",""" +
            """"items":["140 | Bad","230 | Garten"],"left_out":[]}"""
    }
}
