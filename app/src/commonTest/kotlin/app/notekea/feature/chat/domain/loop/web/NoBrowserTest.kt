package app.notekea.feature.chat.domain.loop.web

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.core.web.domain.FakePageBrowser
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.tools.work.AnswerTool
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

class NoBrowserTest {
    private val engine = FakeLlmEngine()
    private val browser = FakePageBrowser()
    private var isMissing = true
    private var wasKept = true

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                FetchTool(
                    {
                        wasKept = wasKept && browser.isOpen
                        if (isMissing) {
                            Outcome.Failure(PageProblem.NO_BROWSER)
                        } else {
                            Outcome.Success("Ein Fuder wiegt viel.")
                        }
                    },
                    pagePassagesOf(engine)
                ),
                AnswerTool()
            )
        )
    )

    private var loopCalls = 0

    private suspend fun lastStep(): AgentStep {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> {
                    RouteReply.of("web")
                }

                ReadingReply.ASKED in asked -> {
                    ReadingReply.webOf(messages)
                }

                asked.startsWith(RouteReply.PERSON_ASKED) -> {
                    RouteReply.NO_PERSON
                }

                !asked.startsWith(LOOP_PROMPT) -> {
                    "Ein Fuder wiegt viel."
                }

                else -> {
                    loopCalls++
                    if (loopCalls == 1) FETCH else """{"tool":"answer","text":"Ein Fuder wiegt viel."}"""
                }
            }
        }

        return loopTurn(engine, NoteTextCache(FakeNoteContentStore()), toolsets, pageBrowser = browser)(
            TurnTask("Lies $PAGE und sag mir, was ein Fuder wiegt"),
            VAULT,
            emptyList(),
            ActionContext("2026-12-28"),
            null
        ).toList().last()
    }

    @Test
    fun `a turn that needs a page and has no browser stops there and says so`() = runTest {
        assertEquals(AgentStep.Stopped(ActionProblem.PageFailed(PageProblem.NO_BROWSER)), lastStep())

        assertEquals(0, loopCalls)
    }

    @Test
    fun `with a browser the same turn answers, all its pages read with one that is closed after it`() = runTest {
        isMissing = false
        val last = lastStep()

        assertEquals(
            listOf(true, true, 1, false),
            listOf(last is AgentStep.Finished, wasKept, browser.openings, browser.isOpen)
        )
    }

    private companion object {
        const val PAGE = "https://example.de/fuder"
        const val FETCH = """{"tool":"fetch","url":"$PAGE"}"""
    }
}
