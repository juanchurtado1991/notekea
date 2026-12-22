package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What count says of tasks and of a property's figures. */
class CountToolTest {
    private val store = FakeNoteContentStore()
    private val count = CountTool(NoteTextCache(store))

    private fun task(isDone: Boolean) = NoteTask(
        0,
        0,
        "a task",
        isDone
    )

    private fun priced(cost: String) = NoteMetadata.NONE.copy(
        properties = listOf(
            NoteProperty(
                "cost",
                PropertyValue.Text(cost)
            )
        )
    )

    private val context = ToolContext(
        VAULT,
        listOf(
            entry(
                "Home.md",
                metadata = NoteMetadata.NONE.copy(
                    tasks = listOf(task(true), task(false), task(false))
                )
            ),
            entry("Water.md", metadata = priced("10.1")),
            entry("Power.md", metadata = priced("20.2"))
        ),
        TurnTask("how many tasks have I completed?"),
        null
    )

    private suspend fun said(what: String): String = replyOf(count, context, CountTool.WHAT to what)

    // "completed tasks" counted every task, done or not: the count of tasks says how many of them are each.
    @Test
    fun `tasks are counted with how many of them are open and how many done`() = runTest {
        assertEquals(
            listOf(
                "count: 3 tasks in the vault: 2 open, 1 done.",
                "count: 2 open tasks in the vault.",
                "count: 1 done tasks in the vault."
            ),
            listOf("completed tasks", "open tasks", "done tasks").map { said(it) }
        )
    }

    // "How much did I spend in Tokyo" was answered with every day's spending.
    @Test
    fun `a word's figures are added with how to have some of them, and those alone when asked`() = runTest {
        store.texts[RelativePath("Water.md")] = "## Tokyo\nSpent: 10\nSpent: 20\n\n## Kyoto\nSpent: 5"

        val whole = said("spent")
        val some = replyOf(count, context, CountTool.WHAT to "spent", CountTool.ONLY to "tokyo")

        assertEquals(
            listOf(true, true, true),
            listOf(
                "add up to 35." in whole,
                "call count again with only" in whole,
                some.endsWith("These 2 figures add up to 30.")
            )
        )
    }

    @Test
    fun `a property's figures are summed as a person writes the sum`() = runTest {
        assertEquals(
            "count: cost sums 30.3 over 2 notes (Water 10.1, Power 20.2).",
            said("cost")
        )
    }
}
