package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.finish.TurnEnd
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolArgument
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A turn that added no change never says it made one. */
class UnchangedEndTest {
    private val engine = FakeLlmEngine()

    private val cache = NoteTextCache(
        FakeNoteContentStore()
    )

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ORGANIZE to listOf(
                    ChangeTools.setProperty,
                    ProposeTool(),
                    AnswerTool()
                ),
                WorkKind.ASK to listOf(AnswerTool())
            )
        )
    )

    // What the last prompt, the answer's, tells the model, and the turn's end, of a request that asks for [changes].
    private suspend fun endOf(call: String, vararg changes: AskedChange): Pair<AgentStep, Boolean> =
        endOf(call, TurnTask(TASK), emptyList(), *changes)

    // The same of [task], whose changes [done] are made: only its first message asks for [changes].
    private suspend fun endOf(
        call: String,
        task: TurnTask,
        done: List<ActionStep>,
        vararg changes: AskedChange
    ): Pair<AgentStep, Boolean> {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                ReadingReply.ASKED in asked && TASK in messages.last().text -> ReadingReply.of(*changes)
                ReadingReply.ASKED in asked -> ReadingReply.of()
                asked.startsWith(LOOP_PROMPT) -> call
                else -> SAID
            }
        }

        val last = runTurn(
            task,
            VAULT,
            listOf(entry("Books/Sapiens.md")),
            ActionContext("2026-11-17", notes = listOf("Books/Sapiens"), done = done),
            null
        ).toList()
            .last()

        val written = engine.generated.last().joinToString("\n") { it.text }
        return last to (TurnEnd.NOTHING_CHANGED in written)
    }

    @Test
    fun `an empty proposal ends on an answer written knowing nothing was changed, not on its summary`() = runTest {
        assertEquals(
            AgentStep.Finished(SAID) to true,
            endOf(PROPOSE, AskedChange.PROPERTY)
        )
    }

    // "I have lowered the rating", with no change tried: only a change refused was told to the answer.
    @Test
    fun `an answer to a change asked and never made is written knowing nothing was changed`() = runTest {
        assertEquals(
            listOf(AgentStep.Finished(SAID) to true, AgentStep.Finished(LOWERED) to false),
            listOf(endOf(ANSWER, AskedChange.PROPERTY), endOf(ANSWER))
        )
    }

    // The open conversations of 2026-12-28: whether "I have lowered it" settles the request was asked with no word that
    // nothing was changed, and it was shown.
    @Test
    fun `an answer that says a change was made when none was is not shown`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                ReadingReply.ASKED in asked -> ReadingReply.of(AskedChange.PROPERTY)
                asked.startsWith(LOOP_PROMPT) -> ANSWER
                asked.startsWith("You list the names") -> """{"names":[],"aside":[]}"""
                asked.startsWith("Say how much") -> """{"holds":"nothing"}"""
                "nothing was changed in their notes" in asked -> """{"told":"no"}"""
                asked.startsWith("You are given what") -> """{"told":"yes"}"""
                else -> LOWERED
            }
        }

        val last = runTurn(
            TurnTask(TASK),
            VAULT,
            listOf(entry("Books/Sapiens.md")),
            ActionContext("2026-12-28", notes = listOf("Books/Sapiens")),
            null
        ).toList()
            .last()

        assertTrue(AnswerPrompt.isNotFoundReply((last as AgentStep.Finished).summary))
    }

    // "Créala" was answered "created" with nothing made; and a message after the change was made was told none was.
    @Test
    fun `a message that goes on with a change is written knowing nothing was changed while it is not made`() = runTest {
        val task = TurnTask(TASK).goingOn("go on, please")
        val made = ActionStep(ActionKind.SET_PROPERTY)

        assertEquals(
            listOf(true, false),
            listOf(emptyList<ActionStep>(), listOf(made)).map { endOf(ANSWER, task, it, AskedChange.PROPERTY).second }
        )
    }

    // Written from nothing found, the answer would tell of a change in place of what the notes lack.
    @Test
    fun `a change not made whose searches came back empty is no answer of a change`() = runTest {
        val told = listOf(ToolResult("Nothing found.", true), ToolResult("Sapiens is rated 5.")).map { result ->
            val calls = ArrayDeque(listOf(LOOK))
            val before = engine.generated.size

            engine.reply = { messages ->
                val asked = messages.first().text

                when {
                    asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                    ReadingReply.ASKED in asked -> ReadingReply.of(AskedChange.PROPERTY)
                    asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: ANSWER
                    else -> SAID
                }
            }

            loopTurn(
                engine,
                cache,
                Toolsets(mapOf(WorkKind.ORGANIZE to listOf(Looking(result), ChangeTools.setProperty, AnswerTool())))
            )(
                TurnTask(TASK),
                VAULT,
                listOf(entry("Books/Sapiens.md")),
                ActionContext("2026-11-17"),
                null
            ).toList()

            engine
                .generated
                .drop(before)
                .any { prompt -> prompt.any { TurnEnd.NOTHING_CHANGED in it.text } }
        }

        assertEquals(listOf(false, true), told)
    }

    // A tool that looks and gives back [result].
    private class Looking(private val result: ToolResult) : ChatTool {
        override val name = "look"
        override val description = "what the notes say."
        override val arguments = listOf(ToolArgument("query"))
        override val effect = ToolEffect.READS

        override suspend fun targetOf(call: ToolCall, context: ToolContext): String = call.text("query")

        override suspend fun run(call: ToolCall, context: ToolContext): ToolResult = result
    }

    private companion object {
        const val LOOK = """{"tool":"look","query":"Sapiens"}"""
        const val TASK = "lower the rating of Sapiens to 3"
        const val SAID = "I could not change the rating."
        const val LOWERED = "Lowered the rating of Sapiens to 3."
        const val PROPOSE = """{"tool":"propose","summary":"$LOWERED"}"""
        const val ANSWER = """{"tool":"answer","text":"$LOWERED"}"""
    }
}
