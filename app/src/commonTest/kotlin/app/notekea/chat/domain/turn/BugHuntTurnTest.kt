package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.finish.TurnEnd
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.ComposeNotesUseCase
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

/**
 * Bugs of the loop's code found by the bug hunt of 2026-11-17, each driven through a turn: questions the loop itself
 * asked for held back, a folder the task names ignored, an end naming every note a task about one could mean, a
 * refused change ending a turn that answered, and a refused call offered again at once.
 */
class BugHuntTurnTest {
    private val engine = FakeLlmEngine()

    private val cache = NoteTextCache(
        FakeNoteContentStore()
    )

    private val searched = mutableListOf<String>()

    // The frame a test gives its turn, as the frame's model would say it; none when a test gives none.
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
        FrameSource { _, _, _, _, _, _, _ -> frames.lastOrNull() }
    )

    private fun frameOf(count: FrameCount, meant: List<String>, shown: List<String>) = TaskFrame(
        meant.map { FrameTarget(RelativePath(it)) },
        count,
        shown.map { RelativePath(it) }
    )

    // The model makes [calls] in turn, then answers; every answer written is [WRITTEN].
    private suspend fun run(
        task: String,
        paths: List<String>,
        calls: List<String>
    ): List<AgentStep> {
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> ROUTE
                asked.startsWith(CALLS) -> left.removeFirstOrNull() ?: ANSWER
                asked == WordsQuestions.CONTACT.system -> """{"contact":"teléfono"}"""
                else -> WRITTEN
            }
        }

        return runTurn(
            task,
            VAULT,
            paths.map { entry(it) },
            ActionContext(
                "2026-11-17",
                notes = paths.map { it.removeSuffix(".md") }
            ),
            null
        ).toList()
    }

    private fun callPrompts(): List<String> = engine
        .generated
        .filter { it.first().text.startsWith(CALLS) }
        .map { it.last().text }

    private fun callSchemas(): List<String> = engine
        .options
        .mapNotNull { it.jsonSchema }
        .filter {
            "\"tool\"" in it
        }

    // L4: "2 notes are named Goals 2027 … ask_user with them as the options", then the question held as unread.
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

        assertEquals(
            true,
            steps.last() is AgentStep.Asked
        )
    }

    // L5: "the work budget" with Home/Budget 2026 and Work/Budget 2026 was told to ask which.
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
                callPrompts()[1]
        )
    }

    // L10, the loop's eighth run: "Laura's phone" answered with both Lauras' phones.
    @Test
    fun `a task about one note that ends naming every note it could mean is held for the question`() = runTest {
        val lauras = listOf("People/Laura Castro.md", "People/Laura Méndez.md")

        frames += frameOf(FrameCount.ONE, lauras, lauras)

        val steps = run(
            "what is the phone of Laura?",
            listOf("People/Laura Castro.md", "People/Laura Méndez.md"),
            listOf(
                """{"tool":"answer","text":"Laura Castro: 8701-9032. Laura Méndez: 8712-6650."}""",
                """{"tool":"ask_user","question":"Which Laura?","options":["Laura Castro","Laura Méndez"]}"""
            )
        )

        assertEquals(
            true,
            steps.last() is AgentStep.Asked
        )
    }

    // L12: a change tool's "ask_user when the task does not say", then the question held as needless.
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
                callPrompts().any {
                    "(Not asked" in it
                }
            )
        )
    }

    // L14: a web turn's refused append, then the right answer, ended as "No change was added".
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

    // E3: at temperature 0 the 4B made one refused call four times running.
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

    // L6: `\b` is ASCII on the JVM, so a note whose title starts with "Á" was never seen in a search.
    @Test
    fun `a person's details searched by a title that starts with an accent are refused`() = runTest {
        run(
            "find Ángela's phone",
            listOf("People/Ángela Ruiz.md"),
            listOf("""{"tool":"web_search","query":"teléfono de Ángela Ruiz"}""")
        )

        assertEquals(
            listOf(true, emptyList<String>()),
            listOf(
                "a person's phone, address or email is never looked up" in callPrompts()[1],
                searched
            )
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ROUTE = """{"work":"ask","skill":"none"}"""
        const val ANSWER = """{"tool":"answer","text":"Done."}"""
        const val WRITTEN = "The answer."
        const val TAGGING = "\"const\":\"add_tag\""
    }
}
