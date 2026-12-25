package app.notekea.chat.domain.loop.web

import app.notekea.charts.data.GhostChartCodec
import app.notekea.chat.domain.ChatExchange
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeNoteFileOperations
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.shell.data.chat.ChartsForChat
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A page is cited by its number all along a turn, and the person only sees its link. */
class PageNumbersTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val tools = listOf(
        FetchTool({ Outcome.Success(TEXT) }, pagePassagesOf(engine)),
        ChangeTools.append,
        ChangeTools.addTask,
        ChangeTools.changeLine,
        ChangeTools.makeChart,
        AskUserTool(),
        ProposeTool(),
        AnswerTool()
    )

    private val toolsets = Toolsets(mapOf(WorkKind.WEB to tools, WorkKind.WRITE to tools))

    // A turn routed as [route] says, whose model makes [calls] in turn, and writes [answer] when one is asked of it.
    private suspend fun run(
        calls: List<String>,
        answer: String = "",
        change: AskedChange? = null,
        task: String = "what does $PAGE say of basil? add it to Garden",
        route: String = RouteReply.of("web"),
        line: String = LINE
    ): List<AgentStep> {
        store.texts[RelativePath("Garden.md")] = "# Garden\n\n$line"
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> route
                ReadingReply.ASKED in asked && change != null -> ReadingReply.webOf(messages, change)
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                asked.startsWith(LOOP_PROMPT) -> left.removeFirst()
                asked.startsWith("Say how much") -> """{"holds":"all"}"""
                else -> answer
            }
        }

        return loopTurn(
            engine,
            cache,
            toolsets,
            chartMaker = ChartsForChat(GhostChartCodec(), store, FakeNoteFileOperations())
        )(
            TurnTask(task),
            VAULT,
            listOf(entry("Garden.md")),
            ActionContext(
                "2026-12-22",
                notes = listOf("Garden"),
                history = listOf(ChatExchange("when to prune?", "In spring ([prune.example.org]($EARLIER))."))
            ),
            null
        ).toList()
    }

    @Test
    fun `a text added to a note has the links of the pages it numbers, read now or linked by the last answer`() =
        runTest {
            val steps = run(
                listOf(
                    """{"tool":"fetch","url":"$PAGE"}""",
                    """{"tool":"append","note":"Garden","text":"- Prune in spring [@1]\n- Cut the blooms [@2]"}""",
                    """{"tool":"propose","summary":"Added the care of basil [@2]."}"""
                ),
                change = AskedChange.ADD_TEXT
            )

            val added = steps.filterIsInstance<AgentStep.Proposed>().flatMap { it.steps }.map { it.text }
            val first = engine.generated
                .first { it.isLoopCall() }
                .last()
                .text

            assertEquals(
                listOf(
                    listOf(
                        "- Prune in spring [prune.example.org]($EARLIER)\n- Cut the blooms [basil.example.org]($PAGE)"
                    ),
                    true
                ),
                listOf(added, "A: In spring ([@1]).\nPages it links: [@1] $EARLIER" in first)
            )
        }

    // The steps of a turn that read a page and proposes the one change [call] makes.
    private suspend fun proposed(
        call: String,
        change: AskedChange,
        task: String,
        line: String = LINE
    ): List<AgentStep> = run(
        listOf("""{"tool":"fetch","url":"$PAGE"}""", call, call, """{"tool":"propose","summary":"Done."}"""),
        change = change,
        task = task,
        line = line
    )

    // The text of the one change they end with.
    private fun textOf(steps: List<AgentStep>): String = (steps.last() as AgentStep.Proposed)
        .steps
        .single()
        .text
        .orEmpty()

    @Test
    fun `the person's own numbers in a line changed and a text added stay to the letter`() = runTest {
        val line = LINE.replace("3 min", "5 min")
        val text = "Ask Ana [2], see [[12]] and [^1]."

        assertEquals(
            listOf(line, text),
            listOf(
                proposed(
                    """{"tool":"change_line","note":"Garden","line":"$LINE","text":"$line"}""",
                    AskedChange.EDIT_TEXT,
                    "read $PAGE and in Garden change to 5 min: $LINE"
                ),
                proposed(
                    """{"tool":"append","note":"Garden","text":"$text"}""",
                    AskedChange.ADD_TEXT,
                    "read $PAGE and add to Garden: $text"
                )
            ).map { textOf(it) }
        )
    }

    // The line is how the change is found in the note: without its brackets it was in no note. In the new one they
    // are the person's as well, never a page's number.
    @Test
    fun `the note's own line is told as the note has it, whatever it writes in brackets`() = runTest {
        val line = LINE.replace("[2]", "[@1]")
        val text = line.replace("3 min", "5 min")

        val steps = proposed(
            """{"tool":"change_line","note":"Garden","line":"$line","text":"$text"}""",
            AskedChange.EDIT_TEXT,
            "read $PAGE and in Garden change to 5 min: $line",
            line
        )

        val changed = (steps.last() as AgentStep.Proposed).steps.single()
        assertEquals(listOf<String?>(line, text), listOf(changed.line, changed.text))
    }

    @Test
    fun `a chart and the step that shows it have no mark`() = runTest {
        val chart = """{"tool":"make_chart","title":"Prune","text":"Spring comes [@1] -> Cut the blooms [@1]"}"""

        val steps = run(
            listOf(chart, """{"tool":"propose","summary":"Done."}"""),
            change = AskedChange.NEW_NOTE,
            task = "make a flowchart of when to prune",
            route = RouteReply.of("write", "flowchart")
        )

        val drawn = (steps.last() as AgentStep.Proposed)
            .steps
            .single()
            .content
            .single()

        val shown = steps.filterIsInstance<AgentStep.Moving>().map { it.target } + drawn.text

        assertEquals(
            listOf(true, false),
            listOf("Cut the blooms" in shown.last(), shown.any { "[@" in it })
        )
    }

    @Test
    fun `a question has the link of the page it names, and its answers no mark`() = runTest {
        val ask = """{"tool":"ask_user","question":"As [@1] says?","options":["In spring [@1]","In autumn"]}"""

        assertEquals(
            AgentStep.Asked(
                "As [prune.example.org]($EARLIER) says?",
                listOf("In spring", "In autumn")
            ),
            run(
                listOf(ask, ask),
                change = AskedChange.ADD_TEXT,
                task = "add when to prune to Garden",
                route = RouteReply.of("write")
            ).last()
        )
    }

    @Test
    fun `an answer is asked for with each page's mark beside its text, and shown with its link as written`() = runTest {
        val steps = run(
            listOf(
                """{"tool":"fetch","url":"$PAGE"}""",
                """{"tool":"answer","text":"Cut the blooms."}"""
            ),
            "Cut the blooms [@2]."
        )

        val shown = "Cut the blooms [basil.example.org]($PAGE)."
        val written = steps.filterIsInstance<AgentStep.Writing>().map { it.answer }

        assertEquals(
            listOf(shown, shown, true),
            listOf(
                (steps.last() as? AgentStep.Finished)?.summary,
                written.last(),
                engine.generated.any { "Found:\nfetch [@2] \"$PAGE\"" in it.last().text }
            )
        )
    }

    private companion object {
        const val PAGE = "https://basil.example.org/blooms"
        const val EARLIER = "https://prune.example.org/when"
        const val LINE = "- Boil the water [2] for 3 min"
        const val TEXT = "Basil: cut the blooms as soon as they show."
    }
}
