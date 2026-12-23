package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A turn told which note its task means, and held back when it goes against it. */
class SettledTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private fun runTurn(frame: TaskFrame?) = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ASK to listOf(
                    ReadTool(cache),
                    AskUserTool(),
                    AnswerTool()
                )
            )
        ),
        frame?.let {
            FrameSource { _, _, _, _, _, _, _, _ -> it }
        } ?: FrameSource.NONE
    )

    private val herrera = RelativePath("People/Tomás Herrera.md")
    private val vargas = RelativePath("People/Tomás Vargas.md")

    // What the frame's model says of "Tomás from the chess club": Vargas, of the two Tomás it was shown.
    private val chessClub = TaskFrame(
        listOf(FrameTarget(vargas)),
        FrameCount.ONE,
        listOf(herrera, vargas)
    )

    @Test
    fun `the note the frame says is told first, and an answer from the other one is held back`() = runTest {
        val people = listOf(
            entry("People/Tomás Herrera.md"),
            entry(
                "People/Tomás Vargas.md",
                metadata = tags("people", "club")
            )
        )

        store.texts[people[0].file.path] = "# Tomás Herrera\n\nphone: 8890-3317"
        store.texts[people[1].file.path] = "# Tomás Vargas\n\nphone: 8712-6650"

        val prompts = promptsOf(
            "what is the phone number of Tomás from the chess club?",
            people,
            frame = chessClub,
            calls = listOf(
                """{"tool":"read","note":"People/Tomás Herrera"}""",
                """{"tool":"answer","text":"8890-3317"}""",
                """{"tool":"read","note":"People/Tomás Vargas"}""",
                """{"tool":"answer","text":"8712-6650"}""",
                """{"tool":"answer","text":"8712-6650"}"""
            )
        )

        assertEquals(
            listOf(true, true),
            listOf(
                "The task means People/Tomás Vargas. Work on it" in prompts
                    .first()
                    .first()
                    .text,
                "you have not read it. Read it and answer from it." in prompts[2].last().text
            )
        )
    }

    // The run after the bug hunt: "the budget" answered with both budgets, though one was the note meant.
    @Test
    fun `a namesake of the note meant is not read, and its figures reach no answer`() = runTest {
        val budgets = listOf("Home/Budget 2026.md", "Work/Budget 2026.md").map {
            entry(it)
        }

        store.texts[budgets[0].file.path] = "# Budget 2026\n\n9,600 USD in all."
        store.texts[budgets[1].file.path] = "# Budget 2026\n\n68,000 USD in all."

        val prompts = promptsOf(
            "what's the total of the household budget?",
            budgets,
            frame = TaskFrame(
                listOf(FrameTarget(budgets[0].file.path)),
                FrameCount.ONE,
                budgets.map { it.file.path }
            ),
            calls = listOf(
                """{"tool":"read","note":"Home/Budget 2026"}""",
                """{"tool":"read","note":"Work/Budget 2026"}""",
                """{"tool":"answer","text":"9,600 USD"}"""
            )
        )

        val last = prompts.last().last().text

        assertEquals(
            listOf(3, true, false),
            listOf(
                prompts.size,
                "not the note the task means, Home/Budget 2026" in last,
                "68,000" in last
            )
        )
    }

    // The run after the bug hunt: asked "the chess one or the other?", options that name no note.
    @Test
    fun `a question the note meant already answers is not asked, whatever its options say`() = runTest {
        val people = listOf(
            entry("People/Tomás Herrera.md"),
            entry(
                "People/Tomás Vargas.md",
                metadata = tags("people", "club")
            )
        )

        store.texts[people[1].file.path] = "# Tomás Vargas\n\nphone: 8712-6650"

        val prompts = promptsOf(
            "what is the phone number of Tomás from the chess club?",
            people,
            frame = chessClub,
            calls = listOf(
                """{"tool":"read","note":"People/Tomás Vargas"}""",
                """{"tool":"ask_user","question":"Which?","options":["The chess one","The other"]}""",
                """{"tool":"answer","text":"8712-6650"}"""
            )
        )

        assertEquals(
            true,
            "Not asked: the task is a question" in prompts[2].last().text
        )
    }

    // The run after the bug hunt: "which of my two budgets is larger?" answered from one, "there is no second".
    @Test
    fun `an answer about several notes of one name waits for the unread one`() = runTest {
        val budgets = listOf("Home/Budget 2026.md", "Work/Budget 2026.md").map { entry(it) }
        store.texts[budgets[0].file.path] = "# Budget 2026\n\n9,600 USD in all."
        store.texts[budgets[1].file.path] = "# Budget 2026\n\n68,000 USD in all."

        val prompts = promptsOf(
            "which of my two budgets is larger, and by how much?",
            budgets,
            frame = TaskFrame(
                budgets.map { FrameTarget(it.file.path) },
                FrameCount.SEVERAL,
                budgets.map { it.file.path }
            ),
            calls = listOf(
                """{"tool":"read","note":"Home/Budget 2026"}""",
                """{"tool":"answer","text":"There is no second budget."}""",
                """{"tool":"answer","text":"The work one is larger."}"""
            )
        )

        assertEquals(
            true,
            "you have not read Work/Budget 2026" in prompts[2].last().text
        )
    }

    // The path of a note at the root is its bare name: the loop's own read was answered "2 notes are named", and the
    // model was then told the note was read above.
    @Test
    fun `an unread note at the root is read by the loop, though others share its name`() = runTest {
        val budgets = listOf("Budget.md", "Work/Budget.md").map { entry(it) }
        store.texts[budgets[0].file.path] = "# Budget\n\n9,600 USD in all."
        store.texts[budgets[1].file.path] = "# Budget\n\n68,000 USD in all."

        val prompts = promptsOf(
            "how much do I have at home?",
            budgets,
            listOf(
                """{"tool":"read","note":"Work/Budget"}""",
                """{"tool":"answer","text":"The Budget at home says nothing."}""",
                """{"tool":"answer","text":"You have 9,600 USD."}"""
            )
        )

        assertEquals(true, "9,600 USD in all." in prompts[2].last().text)
    }

    // A note with no text stayed unread however often it was read.
    @Test
    fun `a note with no text, read once, is not one still to read`() = runTest {
        val plans = (1..2).map { entry("Plans/Plan $it.md") }
        store.texts[plans[0].file.path] = "# Plan 1"
        store.texts[plans[1].file.path] = ""

        val prompts = promptsOf(
            "compare my two plans",
            plans,
            frame = severalOf(plans),
            calls = listOf(
                """{"tool":"read","note":"Plans/Plan 1"}""",
                """{"tool":"read","note":"Plans/Plan 2"}""",
                """{"tool":"answer","text":"The second is empty."}"""
            )
        )

        assertEquals(3, prompts.size)
    }

    private fun severalOf(notes: List<NoteEntry>) = TaskFrame(
        notes.map { FrameTarget(it.file.path) },
        FrameCount.SEVERAL,
        notes.map { it.file.path }
    )

    // The review of 2026-12-21: written as links, the two were taken for notes to read first.
    @Test
    fun `which of two notes of one name is asked at once, however the options are written`() = runTest {
        val goals = listOf("Home/Goals 2027.md", "Work/Goals 2027.md").map { entry(it) }

        val prompts = promptsOf(
            "add run a marathon to my goals",
            goals,
            listOf(
                """{"tool":"ask_user","question":"Which?","options":["[[Home/Goals 2027]]","[[Work/Goals 2027]]"]}"""
            )
        )

        assertEquals(1, prompts.size)
    }

    private suspend fun promptsOf(
        task: String,
        notes: List<NoteEntry>,
        calls: List<String>,
        frame: TaskFrame? = null
    ): List<List<ChatMessage>> {
        val left = ArrayDeque(calls)

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> ROUTE
                asked.startsWith(LOOP_PROMPT) -> left.removeFirst()
                else -> "The answer."
            }
        }

        runTurn(frame = frame)(
            TurnTask(task),
            VAULT,
            notes,
            ActionContext(
                "2026-11-16",
                notes = notes.map { it.file.path.bare() }
            ),
            null
        ).toList()

        return engine.generated.filter { it.isLoopCall() }
    }

    private companion object {
        val ROUTE = RouteReply.of("ask")
    }
}
