package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.web.domain.WebResult
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.understand.AskedChange
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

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
                FetchTool({ Outcome.Success("A page.") }, pagePassagesOf(engine)),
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

    private suspend fun run(
        task: String,
        work: String,
        calls: List<String>,
        paths: List<String> = emptyList(),
        runTurn: RunTurnUseCase = this.runTurn,
        changes: List<AskedChange> = emptyList()
    ): List<AgentStep> {
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of(work)
                }

                asked.startsWith(RouteReply.PERSON_ASKED) -> {
                    RouteReply.NO_PERSON
                }

                asked == WordsQuestions.BUYING.system -> {
                    val query = messages.last().text
                    if ("buy" in query) """{"buying":"buy"}""" else """{"buying":""}"""
                }

                ReadingReply.ASKED in asked -> {
                    if (work == "web") {
                        ReadingReply.webOf(messages, *changes.toTypedArray())
                    } else {
                        ReadingReply.of()
                    }
                }

                asked.startsWith(LOOP_PROMPT) -> {
                    left.removeFirstOrNull() ?: ANSWER
                }

                else -> {
                    "Done."
                }
            }
        }

        return runTurn(
            TurnTask(task),
            VAULT,
            paths.map { entry(it) },
            ActionContext("2026-12-01", notes = paths.map { it.removeSuffix(".md") }),
            null
        ).toList()
    }

    @Test
    fun `a search of the web is never stopped to ask which note, though its words fit several`() = runTest {
        val paths = listOf("Trips/Lisbon.md", "Food/Lisbon.md")
        val notes = paths.map { RelativePath(it) }
        val open = TaskFrame(notes.map { FrameTarget(it) }, FrameCount.ONE, notes)

        val steps = run(
            "search the web for restaurants in Lisbon",
            "web",
            listOf("""{"tool":"web_search","query":"restaurants Lisbon"}"""),
            paths,
            loopTurn(engine, cache, toolsets, FrameSource { _, _, _, _, _, _, _, _ -> open })
        )

        assertEquals(listOf(false, listOf("restaurants Lisbon")), listOf(steps.last() is AgentStep.Asked, searched))
    }

    @Test
    fun `a search of the web that ends in a note there is asks which note before it searches`() = runTest {
        val paths = listOf("Trips/Lisbon.md", "Food/Lisbon.md")
        val notes = paths.map { RelativePath(it) }
        val open = TaskFrame(notes.map { FrameTarget(it) }, FrameCount.ONE, notes)

        val steps = run(
            "search the web for the castle's opening hours and add them to my Lisbon note",
            "web",
            listOf("""{"tool":"web_search","query":"castle opening hours"}"""),
            paths,
            loopTurn(engine, cache, toolsets, FrameSource { _, _, _, _, _, _, _, _ -> open }),
            listOf(AskedChange.ADD_TEXT)
        )

        assertEquals(listOf(true, emptyList<String>()), listOf(steps.last() is AgentStep.Asked, searched))
    }

    @Test
    fun `a search after a note was read says nothing of the note`() = runTest {
        store.texts[RelativePath("Salud/Rodilla.md")] = "# Rodilla\n\nMenisco roto, operación en marzo."
        val task = "lee mi nota Rodilla y busca en internet un buen fisioterapeuta"

        run(
            task,
            "web",
            listOf(
                """{"tool":"web_search","query":"buen fisioterapeuta"}""",
                """{"tool":"read","note":"Rodilla"}""",
                """{"tool":"web_search","query":"fisioterapeuta menisco roto operación"}""",
                """{"tool":"web_search","query":"fisioterapeuta menisco"}"""
            ),
            listOf("Salud/Rodilla.md")
        )

        assertEquals(listOf("buen fisioterapeuta", task), searched)
    }

    @Test
    fun `the question of where the person lives is asked before the search`() = runTest {
        val steps = run(
            "find where to buy a soil moisture sensor online",
            "web",
            listOf("""{"tool":"web_search","query":"buy soil moisture sensor"}""")
        )

        assertEquals(listOf(true, emptyList<String>()), listOf(steps.last() is AgentStep.Asked, searched))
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
    fun `a note written from the notes is not given the web, nor kept from ending for never searching it`() = runTest {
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

        assertEquals(listOf(false, true), listOf(WebSearchTool.NAME in schema, "\"${ProposeTool.NAME}\"" in schema))
    }

    private companion object {
        const val ANSWER = """{"tool":"answer","text":"Done."}"""
    }
}
