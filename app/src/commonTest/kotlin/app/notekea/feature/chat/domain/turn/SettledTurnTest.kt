package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.files.NoteFixtures.tags
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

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

    private val chessClub = TaskFrame(
        listOf(FrameTarget(vargas)),
        FrameCount.ONE,
        listOf(herrera, vargas)
    )

    @Test
    fun `the note the frame says is told first, and read by the loop when the answer is from the other`() = runTest {
        val people = listOf(
            entry("People/Tomás Herrera.md"),
            entry("People/Tomás Vargas.md", metadata = tags("people", "club"))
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
                """{"tool":"answer","text":"8712-6650"}""",
                """{"tool":"answer","text":"8712-6650"}"""
            )
        )

        assertEquals(
            listOf(true, true, true),
            listOf(
                "The task means People/Tomás Vargas. Work on it" in prompts
                    .first()
                    .first()
                    .text,
                "People/Tomás Vargas, the note the task means, which you had not read" in prompts[2].last().text,
                "phone: 8712-6650" in prompts[2].last().text
            )
        )
    }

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
            ActionContext("2026-11-16", notes = notes.map { it.file.path.bare() }),
            null
        ).toList()

        return engine.generated.filter { it.isLoopCall() }
    }

    private companion object {
        val ROUTE = RouteReply.of("ask")
    }
}
