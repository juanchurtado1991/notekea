package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A question to the person once a web turn has read a page. */
class AskedOfPagesTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(FakeNoteContentStore())

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(emptyList()) },
                FetchTool(
                    { Outcome.Success(TIMES) },
                    pagePassagesOf(engine)
                ),
                AskUserTool(),
                AnswerTool()
            )
        )
    )

    private val turn = loopTurn(engine, cache, toolsets)

    // What was found is the page's start alone: its parts score under the gate.
    @Test
    fun `once a page is read ask_user is not offered, and the answer is written from the page`() = runTest {
        engine.scoreOf = { _, _ -> UNDER_THE_GATE }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith("You say whether a request") -> """{"web":"yes"}"""
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"It depends."}"""
                asked.startsWith(ANSWERS) -> """{"holds":"all"}"""
                else -> "$TIMES ([@1])"
            }
        }

        val end = turn(
            TurnTask(TASK),
            VAULT,
            emptyList(),
            ActionContext("2026-12-03", notes = emptyList()),
            null
        ).toList()
            .last()

        assertEquals(
            listOf("$TIMES ([marathon.example.org]($PAGE))", false),
            listOf(
                (end as? AgentStep.Finished)?.summary,
                engine.options.any { AskUserTool.NAME in it.jsonSchema.orEmpty() }
            )
        )
    }

    private companion object {
        const val ANSWERS = "Say how much of what the task asks below answers the task"
        const val PAGE = "https://marathon.example.org/qualify"
        const val TASK = "what is the qualifying time for my age group?\n\n$PAGE"
        const val TIMES = "Men of 35 to 39 qualify with 3:00, women with 3:30."
        const val UNDER_THE_GATE = -9f
    }
}
