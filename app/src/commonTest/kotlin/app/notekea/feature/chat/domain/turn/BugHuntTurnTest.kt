package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.loopTasks
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.finish.TurnEnd
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.model.WordsQuestions
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class BugHuntTurnTest {
    private val engine = FakeLlmEngine()

    private val cache = NoteTextCache(FakeNoteContentStore())

    private val searched = mutableListOf<String>()

    private val frames = mutableListOf<TaskFrame>()

    private val webSearch = WebSearchTool { query, _ ->
        searched += query
        Outcome.Success(emptyList())
    }

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ASK to listOf(
                    ReadTool(cache),
                    webSearch,
                    ChangeTools.append,
                    ChangeTools.addTag,
                    ChangeTools.addTask,
                    AskUserTool(),
                    ProposeTool(),
                    AnswerTool()
                )
            )
        ),
        FrameSource { _, _, _, _, _, _, _, _ -> frames.lastOrNull() }
    )

    private fun frameOf(count: FrameCount, meant: List<String>, shown: List<String>) = TaskFrame(
        meant.map { FrameTarget(RelativePath(it)) },
        count,
        shown.map { RelativePath(it) }
    )

    private suspend fun run(
        task: String,
        paths: List<String>,
        calls: List<String>
    ): List<AgentStep> {
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> ROUTE
                asked.startsWith(LOOP_PROMPT) -> left.removeFirstOrNull() ?: ANSWER
                asked == WordsQuestions.CONTACT.system -> """{"contact":"teléfono"}"""
                else -> WRITTEN
            }
        }

        return runTurn(
            TurnTask(task),
            VAULT,
            paths.map { entry(it) },
            ActionContext("2026-11-17", notes = paths.map { it.removeSuffix(".md") }),
            null
        ).toList()
    }

    private fun callSchemas(): List<String> = engine
        .options
        .mapNotNull { it.jsonSchema }
        .filter {
            "\"tool\"" in it
        }

    @Test
    fun `the question the loop asked for, the paths of one shared name, is asked`() = runTest {
        val steps = run(
            "what do I want to do next year?",
            listOf("Personal/Goals 2027.md", "Work/Goals 2027.md"),
            listOf(
                """{"tool":"read","note":"Goals 2027"}""",
                """{"tool":"ask_user","question":"Which?","options":["Personal/Goals 2027","Work/Goals 2027"]}"""
            )
        )

        assertEquals(true, steps.last() is AgentStep.Asked)
    }

    @Test
    fun `a shared name the frame says which of is told to be called again with that path`() = runTest {
        val budgets = listOf("Home/Budget 2026.md", "Work/Budget 2026.md")

        frames += frameOf(
            FrameCount.ONE,
            budgets.drop(1),
            budgets
        )

        run(
            "what is the total of the work budget?",
            listOf("Home/Budget 2026.md", "Work/Budget 2026.md"),
            listOf("""{"tool":"read","note":"Budget 2026"}""")
        )

        assertEquals(
            true,
            "The task means Work/Budget 2026: call again with that whole path" in
                engine.loopTasks()[1]
        )
    }

    @Test
    fun `a question a refused change told the model to ask is not held back`() = runTest {
        val steps = run(
            "tag Arepas with latin",
            listOf("Recipes/Arepas.md", "Recipes/Black beans.md"),
            listOf(
                """{"tool":"add_tag","notes":"Recipes/Nowhere","tag":"latin"}""",
                """{"tool":"ask_user","question":"Which tag?","options":["latin","latina"]}"""
            )
        )

        assertEquals(
            listOf(true, false),
            listOf(
                steps.last() is AgentStep.Asked,
                engine.loopTasks().any {
                    "(Not asked" in it
                }
            )
        )
    }

    @Test
    fun `an answer after a refused change is kept as the conclusion, the answer told nothing changed`() = runTest {
        val append = """{"tool":"append","note":"Recipes/Nowhere","text":"Corn flour."}"""

        val answers = listOf("They are made of corn flour.", "I added corn flour to the note.")

        val written = answers.map {
            engine.generated.clear()

            run(
                "what are arepas made of?",
                listOf("Recipes/Arepas.md"),
                listOf(append, """{"tool":"answer","text":"$it"}""")
            )

            engine.generated.last().joinToString("\n") { message -> message.text }
        }

        assertEquals(
            listOf(true, true),
            written.zip(answers).map { (prompt, answer) ->
                answer in prompt && TurnEnd.NOTHING_CHANGED in prompt
            }
        )
    }

    @Test
    fun `a refused change's tool is not offered until another call is made`() = runTest {
        run(
            "tag arepas with latin and add a task to buy corn",
            listOf("Recipes/Arepas.md"),
            listOf(
                """{"tool":"add_tag","notes":"Recipes/Nowhere","tag":"latin"}""",
                """{"tool":"add_task","note":"Recipes/Arepas","text":"Buy corn"}"""
            )
        )

        assertEquals(
            listOf(true, false, true),
            callSchemas()
                .take(n = 3)
                .map {
                    TAGGING in it
                }
        )
    }

    @Test
    fun `a person's details searched by a title that starts with an accent are refused`() = runTest {
        run(
            "find Ángela's phone",
            listOf("People/Ángela Ruiz.md"),
            listOf("""{"tool":"web_search","query":"teléfono de Ángela Ruiz"}""")
        )

        assertEquals(
            listOf(true, emptyList<String>()),
            listOf("a person's phone, address or email is never looked up" in engine.loopTasks()[1], searched)
        )
    }

    private companion object {
        val ROUTE = RouteReply.of("ask")
        const val ANSWER = """{"tool":"answer","text":"Done."}"""
        const val WRITTEN = "The answer."
        const val TAGGING = "\"const\":\"add_tag\""
    }
}
