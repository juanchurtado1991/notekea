package app.notekea.feature.chat.domain.loop.web

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.web.pagePassagesOf
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.turn.ReadingReply
import app.notekea.feature.chat.domain.turn.RouteReply
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.turn.loopTurn
import app.notekea.feature.chat.domain.understand.WorkKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

class ReadAheadTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val tipping = RelativePath("Footy/Tipping 2024.md")

    private val toolsets = Toolsets(
        mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(emptyList()) },
                FetchTool({ Outcome.Success(SCORE) }, pagePassagesOf(engine)),
                ReadTool(cache),
                AnswerTool()
            )
        )
    )

    private val turn = loopTurn(
        engine,
        cache,
        toolsets,
        FrameSource { _, _, _, _, _, _, _, _ ->
            TaskFrame(
                listOf(FrameTarget(tipping)),
                FrameCount.ONE,
                listOf(tipping)
            )
        }
    )

    private suspend fun firstCallOf(task: String): Pair<String, String> {
        store.texts[tipping] = "# Tipping 2024\n\n$TIP"

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("web")
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages)
                asked.startsWith(RouteReply.PERSON_ASKED) -> RouteReply.NO_PERSON
                asked.startsWith(LOOP_PROMPT) -> """{"tool":"answer","text":"Brisbane won."}"""
                else -> "Brisbane won."
            }
        }

        turn(
            TurnTask(task),
            VAULT,
            listOf(entry(tipping.value)),
            ActionContext("2026-12-02", notes = listOf(tipping.bare())),
            null
        ).toList()

        val first = engine.generated.indexOfFirst { it.isLoopCall() }
        val shown = engine.generated[first].joinToString("\n") { it.text }
        return shown to engine.options[first].jsonSchema.orEmpty()
    }

    @Test
    fun `the note a web task means is read by the loop with the page, before the model's first call`() = runTest {
        val (shown, _) = firstCallOf("check my Tipping 2024 note against $PAGE")

        assertEquals(listOf(true, true), listOf(TIP in shown, SCORE in shown))
    }

    @Test
    fun `the note a web task means waits for a page to read, and the search is still offered alone`() = runTest {
        val (shown, offered) = firstCallOf("look up the score my Tipping 2024 note leaves out")

        assertEquals(listOf(false, true, false), listOf(TIP in shown, "web_search" in offered, "answer" in offered))
    }

    private companion object {
        const val PAGE = "https://en.wikipedia.org/wiki/2024_AFL_Grand_Final"
        const val TIP = "Grand Final tip: Sydney by 10 points."
        const val SCORE = "Brisbane Lions 18.12 (120) defeated Sydney Swans 9.6 (60)."
    }
}
