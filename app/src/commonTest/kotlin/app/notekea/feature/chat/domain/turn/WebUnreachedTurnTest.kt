package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.web.domain.WebResult
import app.notekea.core.web.domain.WebSearchProblem
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class WebUnreachedTurnTest {
    private val engine = FakeLlmEngine()

    private suspend fun endOf(vararg replies: Outcome<List<WebResult>, WebSearchProblem>): AgentStep.Finished {
        val searches = ArrayDeque(replies.toList())
        val tools = listOf(WebSearchTool { _, _ -> searches.removeFirst() }, AnswerTool())
        val toolsets = Toolsets(mapOf(WorkKind.ASK to tools, WorkKind.WEB to tools))
        val runTurn = loopTurn(engine, NoteTextCache(FakeNoteContentStore()), toolsets)

        val calls = ArrayDeque(replies.indices.map { """{"tool":"web_search","query":"${QUERIES[it]}"}""" })

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.of(web = "busca en internet")
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith("You say whether a request asks to find out about a private") -> """{"person":"no"}"""
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: """{"tool":"answer","text":"No se."}"""
                asked.startsWith("Write the answer") -> "NOT_FOUND"
                else -> ""
            }
        }

        return runTurn(
            TurnTask("busca en internet el horario del ferry de la isla"),
            VAULT,
            listOf(entry("Viajes/Isla.md")),
            ActionContext("2026-12-28", notes = listOf("Viajes/Isla")),
            null
        ).toList()
            .last() as AgentStep.Finished
    }

    @Test
    fun `a web not reached is told and not offered, and one that gave pages after all is not`() = runTest {
        val offline = Outcome.Failure(WebSearchProblem.OFFLINE)
        val page = WebResult("Ferry", "https://ferry.example/horario", "Sale a las nueve.")

        val ends = listOf(
            endOf(offline),
            endOf(Outcome.Failure(WebSearchProblem.BLOCKED)),
            endOf(offline, Outcome.Success(listOf(page)))
        )

        assertEquals(listOf(WebSearchProblem.OFFLINE, WebSearchProblem.BLOCKED, null), ends.map { it.webProblem })

        assertEquals(listOf(false, false), ends.take(2).map { it.isWebOffered })
    }

    private companion object {
        val QUERIES = listOf("horario ferry isla", "horario del ferry")
    }
}
