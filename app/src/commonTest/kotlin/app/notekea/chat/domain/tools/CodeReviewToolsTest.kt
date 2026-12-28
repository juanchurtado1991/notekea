package app.notekea.chat.domain.tools

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.actions.FoundNotes
import app.notekea.chat.domain.actions.FoundRow
import app.notekea.chat.domain.tools.app.CountTool
import app.notekea.chat.domain.tools.lookup.TasksTool
import app.notekea.chat.domain.tools.reading.DigestTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Edge cases of the tasks, count and digest tools, each test named by the rule it holds. */
class CodeReviewToolsTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val runner = FakeActionRunner()
    private val lease = RelativePath("Home/Lease.md")

    private val cache = NoteTextCache(store)

    private val context = ToolContext(
        VAULT,
        listOf(
            entry(
                lease.value,
                metadata = NoteMetadata.NONE.copy(
                    properties = listOf(
                        NoteProperty(
                            "keywords",
                            PropertyValue.Number("3")
                        )
                    )
                )
            )
        ),
        TurnTask("what is due until tomorrow?"),
        null,
        CalendarDate(2026, 11, 14)
    )

    private suspend fun said(
        tool: ChatTool,
        vararg arguments: Pair<String, String>
    ): String = replyOf(tool, context, *arguments)

    // The code review of 2026-11-22: "today" and "tomorrow" were not read, and every task came back unfiltered.
    @Test
    fun `the tasks tool reads a day said in words, and says which day it cannot read`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                row(
                    "water the plants",
                    CalendarDate(2026, 11, 15)
                ),
                row(
                    "renew the passport",
                    CalendarDate(2027, 2, 3)
                )
            )
        )

        val tasks = TasksTool(runner)
        val soon = said(tasks, "from" to "today", "to" to "tomorrow")

        assertEquals(
            listOf(
                listOf("water the plants"),
                "tasks: I cannot tell which day soon is. Write it as 2026-12-06."
            ),
            listOf(
                listOf("water the plants", "renew the passport").filter {
                    it in soon
                },
                said(tasks, "from" to "soon")
            )
        )
    }

    // The user suite of 2026-12-08: "what tasks do I have pending?" asked for a year found "nothing", as the open
    // tasks were late or undated. From today itself, late ones are kept (LateTasksTest); from another day, said so.
    @Test
    fun `a range that keeps no task says so, then lists every open task`() = runTest {
        runner.found = FoundNotes(
            isTasks = true,
            rows = listOf(
                row(
                    "book the flights",
                    CalendarDate(2026, 11, 1)
                )
            )
        )

        val tasks = TasksTool(runner)
        val pending = said(tasks, "from" to "2026-11-15", "to" to "2027-11-15")

        assertEquals(
            listOf(true, true),
            listOf(
                "No open task is dated 2026-11-15 to 2027-11-15." in pending,
                "book the flights" in pending
            )
        )
    }

    // The user suite of 2026-12-08: "how many notes do I have?" was asked where "none", and never answered.
    @Test
    fun `a place the task does not write and the vault does not hold counts the whole vault`() = runTest {
        val count = CountTool(cache)

        val counted = listOf("none", "tomorrow").map {
            said(count, "what" to "notes", "where" to it)
        }

        assertEquals(
            listOf(
                "count: 1 notes in the whole vault, which has no \"none\".",
                "count: no folder, tag or note \"tomorrow\"."
            ),
            counted
        )
    }

    // The code review of 2026-11-22: a model failure inside a digest was not caught, and ended the whole turn.
    @Test
    fun `a digest whose model fails says its parts were not read`() = runTest {
        store.texts[lease] = "The rent is 950 euros a month."
        engine.failure = LlmError.EngineFailed

        val digest = said(
            DigestTool(engine, cache),
            "notes" to "Lease",
            "question" to "how much is the rent?"
        )

        assertEquals(
            true,
            "could not be read, as the model failed" in digest
        )
    }

    // The code review of 2026-11-22: "keywords" holds "words", so the property was counted as the notes' words.
    @Test
    fun `a property whose name holds words or notes is summed, not counted as them`() = runTest {
        store.texts[lease] = "The rent is 950 euros a month."

        assertEquals(
            "count: keywords sums 3 over 1 notes (Lease 3).",
            said(CountTool(cache), "what" to "figures", "of" to "keywords")
        )
    }

    private fun row(
        text: String,
        date: CalendarDate
    ) = FoundRow(lease, listOf(text), due = "later", date = date)
}
