package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.loopTurn
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A page the request asks to keep as a note. The web exams of 2026-12-02: the E4B clipped 15 of 27 such requests and
 * all 15 were right; where the page was read first, it wrote lines of its own, and 4 of 12 were.
 */
class KeptPageTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())
    private val fetched = mutableListOf<String>()

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(value = emptyList()) },
                FetchTool(
                    pageReader = { url ->
                        fetched += url
                        Outcome.Success(value = "A bushel is a unit of volume.")
                    },
                    pagePassages = pagePassagesOf(engine = engine)
                ),
                ChangeTools.clip,
                ChangeTools.append,
                ProposeTool(),
                AnswerTool()
            )
        )
    )

    private val turn = loopTurn(engine = engine, cache = cache, toolsets = toolsets)

    // A web turn on [task], where the model clips the page and proposes: the tools its first call was offered, and
    // the moves made.
    private suspend fun run(task: String): Pair<String, List<String>> {
        engine.reply = { messages ->
            val asked = messages.first().text

            val isClipped = messages.any {
                "clip: added" in it.text
            }

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"web","skill":"none"}"""
                asked.startsWith(prefix = "You say whether a request") -> """{"web":"yes"}"""
                !asked.startsWith(prefix = CALLS) -> "Kept."
                isClipped -> """{"tool":"propose","summary":"Kept."}"""
                else -> """{"tool":"clip","url":"$PAGE"}"""
            }
        }

        val steps = turn(
            task = task,
            vaultPath = VAULT,
            notes = emptyList(),
            context = ActionContext(today = "2026-12-02", notes = emptyList()),
            openNote = null
        ).toList()

        val first = engine.generated.indexOfFirst(::isCall)
        val moves = steps.filterIsInstance<AgentStep.Moving>().map { it.move }
        return engine.options[first].jsonSchema.orEmpty() to moves
    }

    private fun isCall(messages: List<ChatMessage>): Boolean =
        messages.first().text.startsWith(prefix = CALLS)

    @Test
    fun `a page asked to be kept as a note is not read ahead, and the first call is offered the clip alone`() =
        runTest {
            val (offered, moves) = run(task = "Save $PAGE as a note in my Grain folder.")

            assertEquals(
                expected = listOf(true, false, listOf("clip"), emptyList<String>()),
                actual = listOf("clip" in offered, "append" in offered, moves, fetched)
            )
        }

    @Test
    fun `a page the person ticked under a request for a note is read ahead, with every tool offered`() =
        runTest {
            val (offered, moves) = run(task = "research the bushel and write me a note\n\n$PAGE")

            assertEquals(
                expected = listOf(true, listOf("fetch", "clip"), listOf(PAGE)),
                actual = listOf("append" in offered, moves, fetched)
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val PAGE = "https://en.wikipedia.org/wiki/Bushel"
    }
}
