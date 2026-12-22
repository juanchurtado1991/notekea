package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.WebResult
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The web's checks by what the turn knows of itself, not by the request's words: the route it was given, the
 * query a search sends, and a question the loop asked for.
 */
class WebRouteTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val searched = mutableListOf<String>()

    private val webSearch = WebSearchTool { query, _ ->
        searched += query

        Outcome.Success(
            listOf(
                WebResult(
                    "Courses",
                    "https://www.coursera.org/time",
                    "Time."
                )
            )
        )
    }

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                webSearch,
                FetchTool(
                    { Outcome.Success("A page.") },
                    pagePassagesOf(engine)
                ),
                ReadTool(cache),
                ChangeTools.clip,
                AskUserTool(),
                ProposeTool(),
                AnswerTool()
            ),
            WorkKind.WRITE to listOf(
                ReadTool(cache),
                ChangeTools.writeNote,
                AskUserTool(),
                ProposeTool()
            )
        )
    )

    private val runTurn = loopTurn(engine, cache, toolsets)

    // The model makes [calls] in turn, then answers.
    private suspend fun run(
        task: String,
        work: String,
        calls: List<String>,
        paths: List<String> = emptyList()
    ): List<AgentStep> {
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> {
                    """{"work":"$work","skill":"none"}"""
                }

                asked == WordsQuestions.BUYING.system -> {
                    val query = messages.last().text
                    if ("buy" in query) """{"buying":"buy"}""" else """{"buying":""}"""
                }

                // The web's work is asked for in words here ("online", "search the web").
                ReadingReply.ASKED in asked -> {
                    if (work == "web") {
                        ReadingReply.webOf(messages)
                    } else {
                        ReadingReply.of()
                    }
                }

                asked.startsWith(CALLS) -> {
                    left.removeFirstOrNull() ?: ANSWER
                }

                else -> {
                    "Done."
                }
            }
        }

        return runTurn(
            task,
            VAULT,
            paths.map { entry(it) },
            ActionContext(
                "2026-12-01",
                notes = paths.map { it.removeSuffix(".md") }
            ),
            null
        ).toList()
    }

    private fun callPrompts(): List<String> = engine
        .generated
        .filter { it.first().text.startsWith(CALLS) }
        .map { it.last().text }

    // The Costa Rica bug: told to ask where the person lives, the question was held as "never searched".
    @Test
    fun `the question of where the person lives, asked for by the loop, is asked before the search`() = runTest {
        val buy = """{"tool":"web_search","query":"buy soil moisture sensor"}"""

        val steps = run(
            "find where to buy a soil moisture sensor online",
            "web",
            listOf(
                buy,
                """{"tool":"ask_user","question":"Which country?","options":["Costa Rica","Another"]}""",
                buy
            )
        )

        assertEquals(
            listOf(true, emptyList<String>()),
            listOf(steps.last() is AgentStep.Asked, searched)
        )
    }

    @Test
    fun `a search beside the person's own note found is sent, as its query does not name the note`() = runTest {
        store.texts[RelativePath("Personal/Weekly review.md")] = "# Weekly review"

        run(
            "find my weekly review and search the web for courses on time management",
            "web",
            listOf("""{"tool":"web_search","query":"time management courses"}"""),
            listOf("Personal/Weekly review.md")
        )

        assertEquals(listOf("time management courses"), searched)
    }

    @Test
    fun `a note written from the notes is not given the web, nor held for never searching it`() = runTest {
        store.texts[RelativePath("Learning/Online course.md")] = "# Online course\n\nWeek 1: Kotlin."

        run(
            "summarize my online course notes in a new note",
            "write",
            listOf(
                """{"tool":"write_note","title":"Course","notes":["Learning/Online course"],"text":"Sum."}""",
                """{"tool":"propose","summary":"Writes the summary."}"""
            ),
            listOf("Learning/Online course.md")
        )

        val schema = engine
            .options
            .mapNotNull { it.jsonSchema }
            .first {
                "\"tool\"" in it
            }

        assertEquals(
            listOf(false, false),
            listOf(
                WebSearchTool.NAME in schema,
                callPrompts().any {
                    "nothing was searched" in it
                }
            )
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ANSWER = """{"tool":"answer","text":"Done."}"""
    }
}
