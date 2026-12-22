package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.CheckPlanUseCase
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.reading.OutlineTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.writing.ComposeNotesUseCase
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
 * The loop held to its frame (`docs/agent-frame.md`), whatever the task's words: an open frame is asked, a settled
 * one is not, and a task about several is answered only once each note is read. No word list decides any of it.
 */
class FrameTurnTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val home = RelativePath("Home/Budget.md")
    private val work = RelativePath("Work/Budget.md")

    private fun runTurn(frame: TaskFrame) = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ASK to listOf(ReadTool(cache), AskUserTool(), AnswerTool())
            )
        ),
        FrameSource { _, _, _, _, _, _, _ -> frame }
    )

    // The model's first call is [first]; once the loop has told it anything, its next one is [then].
    private fun script(first: String, then: String) {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith(CALLS) && "(Not" in messages.last().text -> then
                asked.startsWith(CALLS) -> first
                else -> "The total is 900."
            }
        }
    }

    private suspend fun run(frame: TaskFrame): List<AgentStep> = runTurn(frame = frame)(
        "what is the total of the budget?",
        VAULT,
        listOf(entry(home.value), entry(work.value)),
        ActionContext(
            "2026-11-17",
            notes = listOf("Home/Budget", "Work/Budget")
        ),
        null
    ).toList()

    private fun frameOf(count: FrameCount, notes: List<RelativePath>) = TaskFrame(
        notes.map { FrameTarget(it) },
        count,
        listOf(home, work)
    )

    @Test
    fun `an answer where the frame is open is held, and the person is asked with its notes as the options`() = runTest {
        script(ANSWER, ASK)

        val end = run(frameOf(FrameCount.ONE, listOf(home, work))).last()

        assertEquals(
            listOf("Home/Budget", "Work/Budget"),
            (end as? AgentStep.Asked)?.options
        )
    }

    @Test
    fun `a question where the frame says which note is held once, and the turn answers`() = runTest {
        script(ASK, ANSWER)

        val end = run(frameOf(FrameCount.ONE, listOf(work))).last()

        assertEquals(
            true,
            end is AgentStep.Finished
        )
    }

    // Dev, 2026-11-25: asked back of a question nothing left open, the Gemma E4B was right 0 times of 33.
    @Test
    fun `a question nothing left open is never asked back, and ask_user is no longer offered`() = runTest {
        script(ASK, ASK)

        val end = run(frameOf(FrameCount.ONE, listOf(work))).last()

        val offered = engine
            .options
            .drop(n = 1)
            .mapNotNull { it.jsonSchema }
            .filter {
                "\"answer\"" in it
            }

        assertEquals(
            listOf(false, false),
            listOf(
                end is AgentStep.Asked,
                offered.drop(n = 1).any {
                    "ask_user" in it
                }
            )
        )
    }

    @Test
    fun `an answer about several notes with one unread is held, and the loop is told which`() = runTest {
        script(ANSWER, ANSWER)

        run(frameOf(FrameCount.SEVERAL, listOf(home, work)))

        assertEquals(
            true,
            engine.generated.any { call ->
                call.any {
                    "you have not read Home/Budget" in it.text
                }
            }
        )
    }

    // Third suite 26 (2026-12-12): "summarize all my book notes" answered Dune from its headings alone, "a book in the
    // collection". An outline shows headings, not what a note says: the one read is no outline, and is not named.
    @Test
    fun `an answer about every note with one only outlined is held, and the loop is told to read it`() = runTest {
        store.texts[home] = "# Budget\n\n## Rent\n\nRent is 900."
        store.texts[work] = "# Budget\n\nLaptop 1200."

        val calls = ArrayDeque(
            listOf(
                """{"tool":"outline","note":"Home/Budget"}""",
                """{"tool":"read","note":"Work/Budget"}""",
                ANSWER
            )
        )

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You say how a request") -> """{"work":"ask","skill":"none"}"""
                asked.startsWith(CALLS) -> calls.removeFirstOrNull() ?: ANSWER
                else -> "The total is 900."
            }
        }

        loopTurn(
            engine = engine,
            cache = cache,
            toolsets = Toolsets(
                mapOf(
                    WorkKind.ASK to listOf(
                        OutlineTool(cache),
                        ReadTool(cache),
                        AnswerTool()
                    )
                )
            ),
            frames = FrameSource { _, _, _, _, _, _, _ ->
                frameOf(FrameCount.EVERY, emptyList())
            }
        )(
            "summarize all my budgets",
            VAULT,
            listOf(entry(home.value), entry(work.value)),
            ActionContext(
                "2026-11-17",
                notes = listOf("Home/Budget", "Work/Budget")
            ),
            null
        ).toList()

        val told = engine
            .generated
            .flatten()
            .map { it.text }
            .filter {
                "(Not done" in it
            }.map { it.substringAfter(delimiter = "(Not done").substringBefore(")") }

        assertEquals(
            listOf(true, false),
            listOf(
                told.any {
                    "you only outlined Home/Budget:" in it
                },
                told.any {
                    "outlined Work/Budget" in it || "Home/Budget, Work/Budget" in it
                }
            )
        )
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ANSWER = """{"tool":"answer","text":"The total is 900."}"""
        const val ASK = """{"tool":"ask_user","question":"Which budget?","options":["Home/Budget","Work/Budget"]}"""
    }
}
