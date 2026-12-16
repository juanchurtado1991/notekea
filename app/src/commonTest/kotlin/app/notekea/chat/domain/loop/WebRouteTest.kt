package app.notekea.chat.domain.loop

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.chat.domain.tool.words.WordsQuestions
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.chat.domain.tool.work.AskUserTool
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
    private val cache = NoteTextCache(contentStore = store)
    private val searched = mutableListOf<String>()

    private val webSearch = WebSearchTool { query, _ ->
        searched += query

        Outcome.Success(
            value = listOf(
                WebResult(
                    title = "Courses",
                    url = "https://www.coursera.org/time",
                    snippet = "Time."
                )
            )
        )
    }

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WEB to listOf(
                webSearch,
                FetchTool(
                    pageReader = { Outcome.Success(value = "A page.") },
                    pagePassages = pagePassagesOf(engine = engine)
                ),
                ReadTool(noteTextCache = cache),
                ChangeTools.clip,
                AskUserTool(),
                ProposeTool(),
                AnswerTool()
            ),
            WorkKind.WRITE to listOf(
                ReadTool(noteTextCache = cache),
                ChangeTools.writeNote,
                AskUserTool(),
                ProposeTool()
            )
        )
    )

    private val runTurn = loopTurn(engine = engine, cache = cache, toolsets = toolsets)

    // The model makes [calls] in turn, then answers.
    private suspend fun run(
        task: String,
        work: String,
        calls: List<String>,
        paths: List<String> = emptyList()
    ): List<AgentStep> {
        val left = ArrayDeque(elements = calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> {
                    """{"work":"$work","skill":"none"}"""
                }

                asked == WordsQuestions.BUYING.system -> {
                    val query = messages.last().text
                    if ("buy" in query) """{"buying":"buy"}""" else """{"buying":""}"""
                }

                // The web's work is asked for in words here ("online", "search the web").
                ReadingReply.ASKED in asked -> {
                    if (work == "web") {
                        ReadingReply.webOf(messages = messages)
                    } else {
                        ReadingReply.of()
                    }
                }

                asked.startsWith(prefix = CALLS) -> {
                    left.removeFirstOrNull() ?: ANSWER
                }

                else -> {
                    "Done."
                }
            }
        }

        return runTurn(
            task = task,
            vaultPath = VAULT,
            notes = paths.map { entry(path = it) },
            context = ActionContext(
                today = "2026-12-01",
                notes = paths.map { it.removeSuffix(suffix = ".md") }
            ),
            openNote = null
        ).toList()
    }

    private fun callPrompts(): List<String> = engine
        .generated
        .filter { it.first().text.startsWith(prefix = CALLS) }
        .map { it.last().text }

    // The Costa Rica bug: told to ask where the person lives, the question was held as "never searched".
    @Test
    fun `the question of where the person lives, asked for by the loop, is asked before the search`() =
        runTest {
            val buy = """{"tool":"web_search","query":"buy soil moisture sensor"}"""

            val steps = run(
                task = "find where to buy a soil moisture sensor online",
                work = "web",
                calls = listOf(
                    buy,
                    """{"tool":"ask_user","question":"Which country?","options":["Costa Rica","Another"]}""",
                    buy
                )
            )

            assertEquals(
                expected = listOf(true, emptyList<String>()),
                actual = listOf(steps.last() is AgentStep.Asked, searched)
            )
        }

    @Test
    fun `a search beside the person's own note found is sent, as its query does not name the note`() =
        runTest {
            store.texts[RelativePath(value = "Personal/Weekly review.md")] = "# Weekly review"

            run(
                task = "find my weekly review and search the web for courses on time management",
                work = "web",
                calls = listOf("""{"tool":"web_search","query":"time management courses"}"""),
                paths = listOf("Personal/Weekly review.md")
            )

            assertEquals(expected = listOf("time management courses"), actual = searched)
        }

    @Test
    fun `a note written from the notes is not given the web, nor held for never searching it`() =
        runTest {
            store.texts[RelativePath(value = "Learning/Online course.md")] = "# Online course\n\nWeek 1: Kotlin."

            run(
                task = "summarize my online course notes in a new note",
                work = "write",
                calls = listOf(
                    """{"tool":"write_note","title":"Course","notes":["Learning/Online course"],"text":"Sum."}""",
                    """{"tool":"propose","summary":"Writes the summary."}"""
                ),
                paths = listOf("Learning/Online course.md")
            )

            val schema = engine
                .options
                .mapNotNull { it.jsonSchema }
                .first {
                    "\"tool\"" in it
                }

            assertEquals(
                expected = listOf(false, false),
                actual = listOf(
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
