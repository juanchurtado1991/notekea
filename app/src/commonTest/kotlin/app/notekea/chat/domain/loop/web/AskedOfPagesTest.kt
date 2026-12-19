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
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteTextCache
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A question to the person once a web turn has read a page. The web's runs of 2026-12-02: asked then ("did you find
 * it?", "which source shall I use?", an age a note holds), the E2B and the E4B were right 0 times of 25.
 */
class AskedOfPagesTest {
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(value = emptyList()) },
                FetchTool(
                    pageReader = { Outcome.Success(value = TIMES) },
                    pagePassages = pagePassagesOf(engine = engine)
                ),
                AskUserTool(),
                AnswerTool()
            )
        )
    )

    private val turn = loopTurn(engine = engine, cache = cache, toolsets = toolsets)

    // The model asks the person until the loop holds its question; then it answers. What was found is the page's
    // start alone (its parts score under the gate). The turn's end, and whether a later call was offered ask_user.
    private suspend fun run(): Pair<AgentStep, Boolean> {
        engine.scoreOf = { _, _ -> UNDER_THE_GATE }

        engine.reply = { messages ->
            val asked = messages.first().text

            val isHeld = messages.any {
                HELD in it.text
            }

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"web","skill":"none"}"""
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages = messages)
                asked.startsWith(prefix = "You say whether a request") -> """{"web":"yes"}"""
                asked.startsWith(prefix = CALLS) && isHeld -> """{"tool":"answer","text":"It depends."}"""
                asked.startsWith(prefix = CALLS) -> ASK
                asked.startsWith(prefix = ANSWERS) -> """{"holds":"all"}"""
                else -> TIMES
            }
        }

        val end = turn(
            task = TASK,
            vaultPath = VAULT,
            notes = emptyList(),
            context = ActionContext(today = "2026-12-03", notes = emptyList()),
            openNote = null
        )
            .toList()
            .last()

        val offered = engine
            .options
            .mapNotNull { it.jsonSchema }
            .filter {
                "\"answer\"" in it
            }

        val isOfferedAgain = offered
            .drop(n = 1)
            .any {
                AskUserTool.NAME in it
            }

        return end to isOfferedAgain
    }

    @Test
    fun `a question once a page is read is never asked, and ask_user is no longer offered`() =
        runTest {
            val (end, isOfferedAgain) = run()

            assertEquals(
                expected = listOf("$TIMES ([marathon.example.org]($PAGE))", false),
                actual = listOf((end as? AgentStep.Finished)?.summary, isOfferedAgain)
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ANSWERS = "Say how much of what the task asks below answers the task"
        const val HELD = "Not asked: the pages are read"
        const val PAGE = "https://marathon.example.org/qualify"
        const val TASK = "what is the qualifying time for my age group?\n\n$PAGE"
        const val TIMES = "Men of 35 to 39 qualify with 3:00, women with 3:30."
        const val UNDER_THE_GATE = -9f

        const val ASK = """{"tool":"ask_user","question":"Your age?","options":["30","40"]}"""
    }
}
