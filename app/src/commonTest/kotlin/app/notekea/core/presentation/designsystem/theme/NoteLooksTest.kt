package app.notekea.core.presentation.designsystem.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteLooksTest {
    private val looks = NoteLooks("Journal/Daily", "Templates")

    @Test
    fun `daily notes are those in the daily folder, none when they are kept at the root`() {
        assertEquals(
            listOf(true, false, false),
            listOf(
                looks.isDaily("Journal/Daily/2026-11-09.md"),
                looks.isDaily("Journal/Ideas.md"),
                looks
                    .copy(dailyFolder = "")
                    .isDaily("Home.md")
            )
        )
    }

    @Test
    fun `a daily note has a calendar, a template its icon, Home at the root a house and any other note a page`() {
        assertEquals(
            listOf(
                NotekeaIcons.Calendar,
                NotekeaIcons.Template,
                NotekeaIcons.Home,
                NotekeaIcons.Note,
                NotekeaIcons.Note
            ),
            listOf(
                "Journal/Daily/2026-11-09.md",
                "Templates/Meeting.md",
                "Home.md",
                "Recipes/Home.md",
                "Recipes/Arepas.md"
            ).map { looks.iconOf(it) }
        )
    }

    @Test
    fun `a folder with its accents apart looks as the one of the settings`() {
        assertEquals(
            NotekeaIcons.Calendar,
            NoteLooks("di\u00E1rio").iconOf("Dia\u0301rio/2026-11-09.md")
        )
    }
}
