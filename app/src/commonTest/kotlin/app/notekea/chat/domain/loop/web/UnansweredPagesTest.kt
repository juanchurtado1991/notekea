package app.notekea.chat.domain.loop.web

import app.notekea.chat.domain.agent.AgentStep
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
    private val cache = NoteTextCache(contentStore = FakeNoteContentStore())
    private val fetched = mutableListOf<String>()

    private val toolsets = Toolsets(
        byKind = mapOf(
            WorkKind.WEB to listOf(
                WebSearchTool { _, _ -> Outcome.Success(value = emptyList()) },
                FetchTool(
                    pageReader = { url ->
                        fetched += url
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
    private suspend fun run(task: String, answering: String): AgentStep {
        engine.reply = { messages ->
            val asked = messages.first().text

            val isRead = messages.any {
                answering in it.text
            }

            when {
                asked.startsWith(prefix = "You say how a request") -> """{"work":"web","skill":"none"}"""
                asked.startsWith(prefix = "You say whether a request") -> """{"web":"yes"}"""
                asked.startsWith(prefix = CALLS) -> """{"tool":"answer","text":"A marathon is long."}"""
                asked.startsWith(prefix = ANSWERS) -> """{"answers": $isRead}"""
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

        return steps.last()
    }

    @Test
    fun `an answer nothing read backs has the next page read, and is written once one answers`() =
        runTest {
            val end = run(task = "how long is a marathon?\n\n$CLUB\n$RULES", answering = DISTANCE)

            assertEquals(
                expected = listOf(listOf(CLUB, RULES), DISTANCE),
                actual = listOf(fetched, (end as? AgentStep.Finished)?.summary)
            )
        }

    @Test
    fun `an answer the page read backs leaves the other pages unread`() = runTest {
        run(task = "what is the club's news?\n\n$CLUB\n$RULES", answering = NEWS)
        assertEquals(expected = listOf(CLUB), actual = fetched)
    }

    private companion object {
        const val CALLS = "You work on a task in the person's notes"
        const val ANSWERS = "Say whether what was found below answers the task"
        const val CLUB = "https://runclub.example.org/news"
        const val RULES = "https://athletics.example.org/rules"
        const val NEWS = "The club meets on Tuesdays."
        const val DISTANCE = "A marathon is 42.195 kilometres long."
    }
}
