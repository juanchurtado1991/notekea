package app.notekea.chat.domain.plan

import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The folders a step of the chat may name, from the vault's notes, and the last answer's notes and charts. */
class ActionContextTest {
    @Test
    fun `a folder that holds only folders is one a step may name`() {
        val folders = ActionContext.foldersOf(
            paths = listOf(
                RelativePath(value = "Projects/Garden/Tomato plan.md"),
                RelativePath(value = "Home.md")
            )
        )

        assertEquals(
            expected = listOf("Projects", "Projects/Garden"),
            actual = folders
        )
    }

    // "agrégale un paso" to a flowchart the chat drew appended to a note of its name, refused (dogfood 2026-12-08).
    @Test
    fun `the last answer's charts are said apart from its notes, as charts changed by drawing them again`() {
        val context = ActionContext(
            today = "2026-12-08",
            lastNotes = listOf("Recipes/Arepas", "Cómo preparar Arepas.canvas")
        )

        val described = context.described().lines()

        val lines = described.filter {
            "last answer" in it
        }

        assertEquals(
            expected = listOf(
                "Notes of the last answer: Recipes/Arepas",
                "Charts of the last answer (a chart is changed by make_chart, drawn again whole with its title): " +
                    "Cómo preparar Arepas"
            ),
            actual = lines
        )
    }
}
