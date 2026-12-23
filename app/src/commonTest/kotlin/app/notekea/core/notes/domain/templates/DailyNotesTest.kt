package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

class DailyNotesTest {
    private val dailyNotes = DailyNotes()
    private val date = CalendarDate(2026, 10, 26)

    @Test
    fun `a date's note is its name in the format, in the folder, or at the root when the folder is empty`() {
        assertEquals(
            listOf(
                "journal/2026-10-26.md",
                "2026-10-26.md",
                "Daily/2026/10/Monday 26.md"
            ),
            listOf(
                DailyNoteSettings.DEFAULT,
                DailyNoteSettings("", "YYYY-MM-DD", null),
                DailyNoteSettings("Daily", "YYYY/MM/dddd D", null)
            ).map { dailyNotes.pathOf(date, it).value }
        )
    }

    @Test
    fun `only notes in the folder whose name is a date in the format are daily notes`() {
        assertEquals(
            listOf(date, null, null, null, null),
            listOf(
                "journal/2026-10-26.md",
                "2026-10-26.md",
                "journal/Ideas.md",
                "journal/2026-10-26.pdf",
                "journal/Old/2026-10-26.md"
            ).map {
                dailyNotes.dateOf(
                    RelativePath(it),
                    DailyNoteSettings.DEFAULT
                )
            }
        )
    }

    @Test
    fun `a daily note's neighbors are the closest daily notes on each side, skipping missing days`() {
        val notes = listOf(
            "journal/2026-10-20.md",
            "journal/2026-10-22.md",
            "journal/2026-10-26.md",
            "journal/Ideas.md"
        ).map { RelativePath(it) }

        assertEquals(
            listOf(
                DayNeighbors(
                    CalendarDate(2026, 10, 22),
                    RelativePath("journal/2026-10-20.md"),
                    RelativePath("journal/2026-10-26.md")
                ),
                DayNeighbors(
                    date,
                    RelativePath("journal/2026-10-22.md"),
                    null
                ),
                null
            ),
            listOf(
                "journal/2026-10-22.md",
                "journal/2026-10-26.md",
                "journal/Ideas.md"
            ).map {
                dailyNotes.neighborsOf(
                    RelativePath(it),
                    notes,
                    DailyNoteSettings.DEFAULT
                )
            }
        )
    }

    @Test
    fun `a daily note is one too in a folder that writes its accents apart`() {
        assertEquals(
            date,
            dailyNotes.dateOf(
                RelativePath("Di\u0061\u0301rio/2026-10-26.md"),
                DailyNoteSettings.DEFAULT.copy(folder = "di\u00E1rio")
            )
        )
    }
}
