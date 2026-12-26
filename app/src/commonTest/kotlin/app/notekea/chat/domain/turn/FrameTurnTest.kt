package app.notekea.chat.domain.turn

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.finish.Remembering
import app.notekea.chat.domain.frame.FrameCount
import app.notekea.chat.domain.frame.FrameInputs
import app.notekea.chat.domain.frame.FramePrompts
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.FrameTarget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.frame.TaskFramer
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The loop held to its frame, whatever the task's words: an open frame is asked at once, a settled one is not, and a
 * task about several is answered only once each note is read; no word list decides.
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
        FrameSource { _, _, _, _, _, _, _, _ -> frame }
    )

    // The model's first call is [first]; once the loop has told it anything, its next one is [then].
    private fun script(first: String, then: String) {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) && "(Not" in messages.last().text -> then
                asked.startsWith(LOOP_PROMPT) -> first
                else -> "The total is 900."
            }
        }
    }

    private suspend fun run(
        frame: TaskFrame,
        task: TurnTask = TurnTask("what is the total of the budget?"),
        language: String? = null
    ): List<AgentStep> = runTurn(frame = frame)(
        task,
        VAULT,
        listOf(entry(home.value), entry(work.value)),
        ActionContext(
            "2026-11-17",
            notes = listOf("Home/Budget", "Work/Budget"),
            language = language
        ),
        null
    ).toList()

    private fun frameOf(count: FrameCount, notes: List<RelativePath>) = TaskFrame(
        notes.map { FrameTarget(it) },
        count,
        listOf(home, work)
    )

    @Test
    fun `an open frame is asked at once, in the request's language, with its notes and no step of the model`() =
        runTest {
            engine.reply = { RouteReply.of("ask") }

            val open = frameOf(FrameCount.ONE, listOf(home, work)).copy(words = "the budget")
            val end = run(open, language = "Spanish").last()

            assertEquals(
                listOf(
                    AgentStep.Asked(
                        "Which one? (es)",
                        listOf("Home/Budget", "Work/Budget"),
                        Remembering("the budget", listOf(home, work))
                    ),
                    0
                ),
                listOf(end, engine.generated.count { it.isLoopCall() })
            )
        }

    // The whole way of a choice, with the real framer: the question, the option clicked, the request going on with it.
    @Test
    fun `the note chosen is the one the earlier request goes on with`() = runTest {
        val framer = TaskFramer(engine, GhostModelJson())

        val frames = FrameSource { task, _, notes, memory, isChange, near, _, today ->
            val inputs = FrameInputs(task, emptyList(), near, memory, isChange, today, near)
            FrameInputs.frameOf(framer, inputs, notes) { emptyMap() }
        }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked == FramePrompts.COUNT -> """{"count":"one","words":"my plan","which":"","thing":"note"}"""
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> ANSWER
                else -> "Ready."
            }
        }

        suspend fun end(task: TurnTask) = loopTurn(
            engine,
            cache,
            Toolsets(mapOf(WorkKind.ASK to listOf(AskUserTool(), AnswerTool()))),
            frames
        )(
            task,
            VAULT,
            listOf(entry("Plans/Plan A.md"), entry("Plans/Plan B.md")),
            ActionContext("2026-11-17"),
            null
        ).toList().last()

        val task = TurnTask("what is in my plan?")
        val asked = end(task) as AgentStep.Asked
        val answered = end(task.answered(asked.question, asked.options.last()))
        val system = engine.generated
            .first { it.isLoopCall() }
            .first()
            .text

        assertEquals(
            listOf(listOf("Plans/Plan A", "Plans/Plan B"), true, true),
            listOf(asked.options, answered is AgentStep.Finished, "The task means Plans/Plan B." in system)
        )
    }

    // "The second" names neither: asked again in the same words, the person could only click.
    @Test
    fun `a choice answered in words is not asked again, and the model reads what was offered`() = runTest {
        script(ANSWER, ANSWER)

        val options = listOf("Home/Budget", "Work/Budget")
        val asked = TurnTask("what is the total of the budget?").answered("Which one?", "the second", options)
        val end = run(frameOf(FrameCount.ONE, listOf(home, work)), asked).last()

        val system = engine.generated
            .first { it.isLoopCall() }
            .first()
            .text

        assertEquals(
            listOf(true, true),
            listOf(end is AgentStep.Finished, "in this order: Home/Budget; Work/Budget" in system)
        )
    }

    @Test
    fun `a choice answered in words is not asked again by the model either`() = runTest {
        script(ANSWER, ANSWER)

        val options = listOf("Home/Budget", "Work/Budget")
        val asked = TurnTask("what is the total of the budget?").answered("Which one?", "the second", options)

        val end = run(frameOf(FrameCount.ONE, listOf(home, work)), asked).last()

        assertEquals(
            listOf(true, false),
            listOf(
                end is AgentStep.Finished,
                engine.options.any { "\"ask_user\"" in it.jsonSchema.orEmpty() }
            )
        )
    }

    // Once its card is done, the line chosen reads otherwise: "better on Saturday" was asked which one again.
    @Test
    fun `a line chosen is still the choice once the change to it is done`() = runTest {
        val given = mutableListOf<String>()

        val frames = FrameSource { task, _, _, _, _, _, _, _ ->
            given += task
            null
        }

        engine.reply = { messages ->
            if (messages.first().text.startsWith(ROUTER_PROMPT)) RouteReply.of("ask") else ANSWER
        }

        loopTurn(engine, cache, Toolsets(mapOf(WorkKind.ASK to listOf(AnswerTool()))), frames)(
            TurnTask("move the visit").answered("Which one?", "- 12/09 Samuel").goingOn("better on Saturday"),
            VAULT,
            listOf(entry(home.value)),
            ActionContext(
                "2026-11-17",
                done = listOf(ActionStep(ActionKind.CHANGE_LINE, line = "- 12/09 Samuel", text = "12/11 Samuel"))
            ),
            null
        ).toList()

        assertEquals(listOf("- 12/11 Samuel"), given.flatMap { TaskPart.answersIn(it) })
    }

    // Dev, 2026-11-25: asked back of a question nothing left open, the Gemma E4B was right 0 times of 33.
    @Test
    fun `an answer is not offered ask_user where nothing is left open, and is where the note is a guess`() = runTest {
        script(ANSWER, ANSWER)

        val isOffered = listOf(false, true).map { isGuessed ->
            engine.options.clear()

            run(TaskFrame(listOf(FrameTarget(work, isGuessed = isGuessed)), FrameCount.ONE, listOf(home, work)))

            engine.options.any { "\"ask_user\"" in it.jsonSchema.orEmpty() }
        }

        assertEquals(
            listOf(false, true),
            isOffered
        )
    }

    @Test
    fun `a question between the note guessed and another is asked`() = runTest {
        script(ASK, ANSWER)

        val guessed = TaskFrame(listOf(FrameTarget(work, isGuessed = true)), FrameCount.ONE, listOf(home, work))

        assertEquals(
            true,
            run(guessed).last() is AgentStep.Asked
        )
    }

    private companion object {
        const val ANSWER = """{"tool":"answer","text":"The total is 900."}"""
        const val ASK = """{"tool":"ask_user","question":"Which budget?","options":["Home/Budget","Work/Budget"]}"""
    }
}
