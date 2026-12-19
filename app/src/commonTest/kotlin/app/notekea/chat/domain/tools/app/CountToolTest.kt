package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** What count says of tasks and of a property's figures (the code review of 2026-12-01). */
class CountToolTest {
    private val count =
        CountTool(noteTextCache = NoteTextCache(contentStore = FakeNoteContentStore()))

    private fun task(isDone: Boolean) = NoteTask(
        stateIndex = 0,
        endIndex = 0,
        text = "a task",
        isDone = isDone
    )

    private fun priced(cost: String) = NoteMetadata.NONE.copy(
        properties = listOf(
            NoteProperty(
                key = "cost",
                value = PropertyValue.Text(text = cost)
            )
        )
    )

    private val context = ToolContext(
        vaultPath = VAULT,
        notes = listOf(
            entry(
                path = "Home.md",
                metadata = NoteMetadata.NONE.copy(
                    tasks = listOf(task(isDone = true), task(isDone = false), task(isDone = false))
                )
            ),
            entry(path = "Water.md", metadata = priced(cost = "10.1")),
            entry(path = "Power.md", metadata = priced(cost = "20.2"))
        ),
        task = "how many tasks have I completed?",
        openNote = null
    )

    private suspend fun said(what: String): String = count
        .run(
            call = ToolCall(
                name = CountTool.NAME,
                arguments = mapOf(CountTool.WHAT to what)
            ),
            context = context
        )
        .forModel

    // "completed tasks" counted every task, done or not: the count of tasks says how many of them are each.
    @Test
    fun `tasks are counted with how many of them are open and how many done`() = runTest {
        assertEquals(
            expected = listOf(
                "count: 3 tasks in the vault: 2 open, 1 done.",
                "count: 2 open tasks in the vault.",
                "count: 1 done tasks in the vault."
            ),
            actual = listOf("completed tasks", "open tasks", "done tasks").map { said(what = it) }
        )
    }

    @Test
    fun `a property's figures are summed as a person writes the sum`() = runTest {
        assertEquals(
            expected = "count: cost sums 30.3 over 2 notes (Water 10.1, Power 20.2).",
            actual = said(what = "cost")
        )
    }
}
