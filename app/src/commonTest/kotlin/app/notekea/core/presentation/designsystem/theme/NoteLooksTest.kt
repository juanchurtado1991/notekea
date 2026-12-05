package app.notekea.core.presentation.designsystem.theme

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteLooksTest {
    private val looks = NoteLooks(dailyFolder = "Journal/Daily", templatesFolder = "Templates")

    @Test
    fun `daily notes are those in the daily folder, none when they are kept at the root`() {
        assertEquals(
            expected = listOf(true, false, false),
            actual = listOf(
                looks.isDaily(path = "Journal/Daily/2026-11-09.md"),
                looks.isDaily(path = "Journal/Ideas.md"),
                looks
                    .copy(dailyFolder = "")
                    .isDaily(path = "Home.md")
            )
        )
    }

    @Test
    fun `a daily note has a calendar, a template its icon, Home at the root a house and any other note a page`() {
        assertEquals(
            expected = listOf(
                NotekeaIcons.Calendar,
                NotekeaIcons.Template,
                NotekeaIcons.Home,
                NotekeaIcons.Note,
                NotekeaIcons.Note
            ),
            actual = listOf(
                "Journal/Daily/2026-11-09.md",
                "Templates/Meeting.md",
                "Home.md",
                "Recipes/Home.md",
                "Recipes/Arepas.md"
            ).map { looks.iconOf(path = it) }
        )
    }
}
