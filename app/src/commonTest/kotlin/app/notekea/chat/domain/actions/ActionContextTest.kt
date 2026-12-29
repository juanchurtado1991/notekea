package app.notekea.chat.domain.actions

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The folders a step of the chat may name, from the vault's notes, and the last answer's notes and charts. */
class ActionContextTest {
    @Test
    fun `a folder that holds only folders is one a step may name`() {
        val folders = ActionContext.foldersOf(
            listOf(
                RelativePath("Projects/Garden/Tomato plan.md"),
                RelativePath("Home.md")
            )
        )

        assertEquals(
            listOf("Projects", "Projects/Garden"),
            folders
        )
    }

    // "agrégale un paso" to a flowchart the chat drew appended to a note of its name, refused (dogfood 2026-12-08).
    @Test
    fun `the last answer's charts are said apart from its notes, as charts changed by drawing them again`() {
        val context = ActionContext(
            "2026-12-08",
            lastNotes = listOf("Recipes/Arepas", "Cómo preparar Arepas.canvas")
        )

        val described = context.described().lines()

        val lines = described.filter {
            "last answer" in it
        }

        assertEquals(
            listOf(
                "Notes of the last answer: Recipes/Arepas",
                "Charts of the last answer (a chart is changed by make_chart, drawn again whole with its title): " +
                    "Cómo preparar Arepas"
            ),
            lines
        )
    }

    // The measure of 2026-12-29: what the model reads of a note just made is what it read before it was kept by path.
    @Test
    fun `a note the last answer made is told by its name, one it changed or whose name another has by its path`() {
        val context = ActionContext(
            "2026-12-29",
            notes = listOf("Meetings/Sync", "Home/Plan", "Work/Plan", "Home/Shopping"),
            lastNotes = listOf("Meetings/Sync", "Work/Plan", "Home/Shopping"),
            lastMade = listOf("Meetings/Sync", "Work/Plan")
        )

        assertEquals(
            listOf("Notes of the last answer: Sync, Work/Plan, Home/Shopping"),
            context.described().lines().filter { "last answer" in it }
        )
    }

    // The review of 2026-12-19 (T10): the vault's charts were never told, and the last answer's were told twice.
    @Test
    fun `the vault's charts are told once, apart from the last answer's`() {
        val context = ActionContext(
            "2026-12-19",
            lastNotes = listOf("Cómo preparar Arepas.canvas"),
            charts = listOf("Plans/Roadmap.canvas")
        )

        val charts = context.described().lines().filter { it.startsWith("Charts") }

        assertEquals(
            listOf(
                "Charts of the last answer (a chart is changed by make_chart, drawn again whole with its title): " +
                    "Cómo preparar Arepas",
                "Charts (put in a note by link, changed by make_chart): Plans/Roadmap"
            ),
            charts
        )
    }

    // The developer's smoke of 2026-12-14: told twice, the open place read as what the task was about.
    @Test
    fun `the open note is said once, as where the person is when that is known`() {
        val where = "What \"here\" or \"this\" means: the note Journal/Plan."
        val alone = ActionContext("2026-12-14", "Journal/Plan")
        val placed = alone.copy(working = where)

        assertEquals(
            listOf(listOf("Open note: Journal/Plan"), listOf(where)),
            listOf(alone, placed).map { context ->
                context.described().lines().filter {
                    "Journal/Plan" in it
                }
            }
        )
    }
}
