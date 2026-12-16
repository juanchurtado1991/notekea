package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.loop.ReadingReply
import app.notekea.chat.domain.loop.loopTurn
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.domain.tool.web.pagePassagesOf
import app.notekea.chat.domain.tool.work.AnswerTool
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
 * A web turn about to end with nothing found that answers, while a page it may read is unread. The web exams of
 * 2026-12-02: the E2B ended 51 failed turns so after one page, of the several the person had approved.
 */
class UnansweredPagesTest {
    private val engine = FakeLlmEngine()
    private val pagesRead = mutableListOf<String>()
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(value = emptyList()) },
                FetchTool(
                    pageReader = { url ->
                        pagesRead += url
                        Outcome.Success(value = if (url == CLUB) NEWS else DISTANCE)
                    },
                    pagePassages = pagePassagesOf(engine = engine)
                ),
                AnswerTool()
            )
        )
    )

    private val turn = loopTurn(engine = engine, cache = cache, toolsets = toolsets)

    // The model answers at each call; asked whether what was found answers, it says so once [answering] was read.
    // Nothing of a page read beside the one fetched is given here (its parts score under the gate): what the model
    // sees of a page is its start, when the loop fetches it. The fetches made, and the turn's end.
    private suspend fun run(task: String, answering: String): Pair<List<String>, AgentStep> {
        engine.scoreOf = { _, _ -> UNDER_THE_GATE }

        engine.reply = { messages ->
            val asked = messages.first().text

            val isRead = messages.any {
                answering in it.text
            }

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"web","skill":"none"}"""
                ReadingReply.ASKED in asked -> ReadingReply.webOf(messages = messages)
                asked.startsWith(prefix = "You say whether a request") -> """{"web":"yes"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"A marathon is long."}"""
                asked.startsWith(prefix = ANSWERS) -> """{"holds":"${if (isRead) "all" else "nothing"}"}"""
                else -> DISTANCE
            }
        }

        val steps = turn(
            task = task,
            vaultPath = VAULT,
            notes = emptyList(),
            context = ActionContext(today = "2026-12-02", notes = emptyList()),
            openNote = null
        ).toList()

        val fetches = steps.filterIsInstance<AgentStep.Moving>().map { it.target }

        return fetches to steps.last()
    }

    @Test
    fun `an answer nothing read backs has the next page read, and is written once one answers`() =
        runTest {
            val (fetches, end) = run(
                task = "how long is a marathon?\n\n$CLUB\n$RULES",
                answering = DISTANCE
            )

            assertEquals(
                expected = listOf(listOf(CLUB, RULES), "$DISTANCE ([athletics.example.org]($RULES))"),
                actual = listOf(fetches, (end as? AgentStep.Finished)?.summary)
            )
        }

    @Test
    fun `an answer the page read backs leaves the other pages unread`() = runTest {
        val (fetches, _) = run(task = "what is the club's news?\n\n$CLUB\n$RULES", answering = NEWS)
        assertEquals(expected = listOf(CLUB), actual = fetches)
    }

    // The code review of 2026-12-03: past the turn's eighth page, each answer had a page fetched that was not read.
    @Test
    fun `no page past the turn's reads is fetched for an answer, and the answer is written`() =
        runTest {
            val pages = (1..12).map { "https://club$it.example.org/news" }

            val (fetches, end) = run(
                task = "how long is a marathon?\n\n${pages.joinToString(separator = "\n")}",
                answering = "never read"
            )

            assertEquals(
                expected = listOf(true, true),
                actual = listOf(
                    pagesRead.containsAll(elements = fetches),
                    end is AgentStep.Finished
                )
            )
        }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ANSWERS = "Say how much of what the task asks"
        const val CLUB = "https://runclub.example.org/news"
        const val RULES = "https://athletics.example.org/rules"
        const val NEWS = "The club meets on Tuesdays."
        const val DISTANCE = "A marathon is 42.195 kilometres long."
        const val UNDER_THE_GATE = -9f
    }
}
