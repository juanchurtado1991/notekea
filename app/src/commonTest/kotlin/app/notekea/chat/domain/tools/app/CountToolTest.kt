package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolRegistry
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

    private suspend fun figuresOf(of: String, where: ToolContext = context): String =
        replyOf(count, where, CountTool.WHAT to CountTool.FIGURES, CountTool.OF to of)

    // What to count was read by the English words "note", "word" and "task", whatever language the model wrote.
    @Test
    fun `what to count is one of a list the grammar holds, and a property or a word goes apart`() = runTest {
        val schema = ToolRegistry(listOf(count)).schema()
        val listed = "\"what\":{\"enum\":[\"notes\",\"words\",\"tasks\",\"open tasks\",\"done tasks\",\"figures\"]}"
        val noted = priced("5").copy(properties = listOf(NoteProperty("Notizen", PropertyValue.Text("7"))))

        val vault = ToolContext(
            VAULT,
            listOf(entry("Garten.md", metadata = noted)),
            TurnTask("wie viele Notizen ergibt das?"),
            null
        )

        assertEquals(
            listOf(true, "count: Notizen sums 7 over 1 notes (Garten 7)."),
            listOf(listed in schema, figuresOf("Notizen", vault))
        )
    }

    @Test
    fun `figures of nothing named are asked for`() = runTest {
        assertEquals(
            "count: say in of which property to sum, or the word the figures are written with.",
            said("figures")
        )
    }

    @Test
    fun `tasks are counted with how many of them are open and how many done`() = runTest {
        assertEquals(
            listOf(
                "count: 3 tasks in the vault: 2 open, 1 done.",
                "count: 2 open tasks in the vault.",
                "count: 1 done tasks in the vault."
            ),
            listOf("tasks", "open tasks", "done tasks").map { said(it) }
        )
    }

    // "How much did I spend in Tokyo" was answered with every day's spending: "days" is written all over the vault.
    @Test
    fun `a word's figures are added, and apart those a telling word of the task picks out`() = runTest {
        val vault = listOf("Trip.md") + (1..5).map { "Day $it.md" }
        store.texts[RelativePath("Trip.md")] =
            "## First days, Tokyo\nSpent: 10\n\n## Tokyo\nSpent: 20\n\n## Kyoto\nSpent: 5"
        (1..5).forEach { store.texts[RelativePath("Day $it.md")] = "One of many days." }

        val said = replyOf(
            count,
            ToolContext(
                VAULT,
                vault.map { entry(it) },
                TurnTask("how much did I spend those days in Tokyo?"),
                null
            ),
            CountTool.WHAT to CountTool.FIGURES,
            CountTool.OF to "spent",
            CountTool.WHERE to "Trip"
        )

        assertEquals(
            "These 3 figures add up to 35.\nOf them, the 2 that write \"tokyo\" add up to 30, and the other 1 to 5: " +
                "count only those the task asks for.",
            said.lines().takeLast(2).joinToString("\n")
        )
    }

    @Test
    fun `a word written all over the vault with its accent apart picks out nothing`() = runTest {
        val vault = listOf("Trip.md") + (1..5).map { "Day $it.md" }
        store.texts[RelativePath("Trip.md")] = "## Málaga\nSpent: 10\n\n## Ronda\nSpent: 20"
        (1..5).forEach { store.texts[RelativePath("Day $it.md")] = "A day in Ma\u0301laga." }

        val said = replyOf(
            count,
            ToolContext(VAULT, vault.map { entry(it) }, TurnTask("what did I spend in Málaga?"), null),
            CountTool.WHAT to CountTool.FIGURES,
            CountTool.OF to "spent",
            CountTool.WHERE to "Trip"
        )

        assertEquals("These 2 figures add up to 30.", said.lines().last())
    }

    @Test
    fun `a property's figures are summed as a person writes the sum`() = runTest {
        assertEquals(
            "count: cost sums 30.3 over 2 notes (Water 10.1, Power 20.2).",
            figuresOf("cost")
        )
    }

    // A price a note writes in words was left out of the sum with no word of it.
    @Test
    fun `a note whose property is no figure is said not to be added, and its currency is read`() = runTest {
        val garden = ToolContext(
            VAULT,
            listOf("Erde.md" to "12,50 €", "Zaun.md" to "-2,50 €", "Baum.md" to "etwa 30").map { (name, cost) ->
                entry(name, metadata = priced(cost))
            },
            TurnTask("was kostet der Garten?"),
            null
        )

        assertEquals(
            "count: cost sums 10 over 2 notes (Erde 12.5, Zaun -2.5). Not added, as what they hold is no figure: Baum.",
            figuresOf("cost", garden)
        )
    }

    // "open hours" counted the open tasks, and "meeting notes" every note of the vault, each called what was asked.
    @Test
    fun `a property or a thing that holds a word count knows is not taken for it`() = runTest {
        val opened = NoteMetadata.NONE.copy(
            properties = listOf(
                NoteProperty("open hours", PropertyValue.Text("40"))
            )
        )

        val shops = ToolContext(
            VAULT,
            context.notes + entry("Bakery.md", metadata = opened),
            TurnTask("how many open hours do my shops add up to?"),
            null
        )

        assertEquals(
            listOf("count: open hours sums 40 over 1 notes (Bakery 40).", true),
            listOf(
                figuresOf("open hours", shops),
                "\"meeting notes\" or writes it" in figuresOf("meeting notes", shops)
            )
        )
    }
}
