package app.notekea.feature.chat.domain.loop.web

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.AskUserTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.ReadingReply
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.turn.loopTurn
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class AskedOfPagesTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(FakeNoteContentStore())

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(emptyList()) },
                FetchTool({ Outcome.Success(TIMES) }, pagePassagesOf(engine)),
                AskUserTool(),
                AnswerTool()
            )
        )
    )

    private val turn = loopTurn(engine, cache, toolsets)

    @Test
    fun `once a page is read ask_user is not offered, and the answer is written from the page`() = runTest {
        engine.scoreOf = { _, _ -> UNDER_THE_GATE }

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith(RouteReply.PERSON_ASKED) -> RouteReply.NO_PERSON
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"It depends."}"""
                asked.startsWith(ANSWERS) -> """{"holds":"all"}"""
                else -> TIMES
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
