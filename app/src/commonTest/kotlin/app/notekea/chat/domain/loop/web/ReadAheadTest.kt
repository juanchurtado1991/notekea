package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.loop.WebAskedReply
import app.notekea.chat.domain.loop.frame.FrameCount
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.frame.FrameTarget
import app.notekea.chat.domain.loop.frame.TaskFrame
import app.notekea.chat.domain.loop.loopTurn
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.lookup.ReadTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.ChatMessage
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

/**
 * The note a task of the web means, read by the loop with the page. The web exams of 2026-12-02: the E2B answered 26
 * of its 50 requests of a note and the web from the page alone, and each one the 12B got right with a page had read
 * both.
 */
class ReadAheadTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(contentStore = store)
    private val tipping = RelativePath(value = "Footy/Tipping 2024.md")

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(value = emptyList()) },
                FetchTool(
                    pageReader = { Outcome.Success(value = SCORE) },
                    pagePassages = pagePassagesOf(engine = engine)
                ),
                ReadTool(noteTextCache = cache),
                AnswerTool()
            )
        )
    )

    // The frame settles that the task means the Tipping note.
    private val turn = loopTurn(
        engine = engine,
        cache = cache,
        toolsets = toolsets,
        frames = FrameSource { _, _, _, _, _, _, _ ->
            TaskFrame(
                targets = listOf(FrameTarget(note = tipping)),
                count = FrameCount.ONE,
                candidates = listOf(tipping)
            )
        }
    )

    // The model's first call of a web turn on [task], where it answers at once: what it is shown, and the tools it
    // is offered.
    private suspend fun firstCallOf(task: String): Pair<String, String> {
        store.texts[tipping] = "# Tipping 2024\n\n$TIP"

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"web","skill":"none"}"""
                "asks to use the web" in asked -> WebAskedReply.yesOf(messages = messages)
                asked.startsWith(prefix = "You say whether a request") -> """{"web":"yes"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"Brisbane won."}"""
                else -> "Brisbane won."
            }
        }

        turn(
            task = task,
            vaultPath = VAULT,
            notes = listOf(entry(path = tipping.value)),
            context = ActionContext(
                today = "2026-12-02",
                notes = listOf(tipping.bare())
            ),
            openNote = null
        ).toList()

        val first = engine.generated.indexOfFirst(::isCall)
        val shown = engine.generated[first].joinToString(separator = "\n") { it.text }
        return shown to engine.options[first].jsonSchema.orEmpty()
    }

    private fun isCall(messages: List<ChatMessage>): Boolean =
        messages.first().text.startsWith(prefix = CALLS)

    @Test
    fun `the note a web task means is read by the loop with the page, before the model's first call`() =
        runTest {
            val (shown, _) = firstCallOf(task = "check my Tipping 2024 note against $PAGE")

            assertEquals(
                expected = listOf(true, true),
                actual = listOf(TIP in shown, SCORE in shown)
            )
        }

    @Test
    fun `the note a web task means waits for a page to read, and the search is still offered alone`() =
        runTest {
            val (shown, offered) = firstCallOf(task = "look up the score my Tipping 2024 note leaves out")

            assertEquals(
                expected = listOf(false, true, false),
                actual = listOf(TIP in shown, "web_search" in offered, "answer" in offered)
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val PAGE = "https://en.wikipedia.org/wiki/2024_AFL_Grand_Final"
        const val TIP = "Grand Final tip: Sydney by 10 points."
        const val SCORE = "Brisbane Lions 18.12 (120) defeated Sydney Swans 9.6 (60)."
    }
}
