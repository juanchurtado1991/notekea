package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.FakeCalendarLanguages
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The language of a vault's daily notes, told by the notes alone. */
class DailyNoteLanguagesTest {
    private val platform = FakeCalendarLanguages(
        listOf(FakeCalendarLanguages.CROATIAN, FakeCalendarLanguages.FRENCH, FakeCalendarLanguages.POLISH)
    )
    private val languages = DailyNoteLanguages(platform)
    private val dailyNotes = DailyNotes()

    @Test
    fun `days in English, or in a format without names, ask for no language and stay as they are`() {
        val found = listOf(
            languagesOf("dddd D MMMM YYYY", "Wednesday 23 December 2026", "Shopping list"),
            languagesOf("dddd D MMMM YYYY"),
            languagesOf("YYYY-MM-DD", "mercredi 23 décembre 2026")
        )

        assertEquals(List(3) { listOf(CalendarNames.ENGLISH) } to 0, found to platform.askedCount)
    }

    @Test
    fun `the language most days are named in comes first, and days in English are still read`() {
        val found = languagesOf(
            "dddd D MMMM YYYY",
            "mercredi 23 décembre 2026",
            "mardi 22 décembre 2026",
            "Monday 21 December 2026"
        )

        assertEquals(listOf(FakeCalendarLanguages.FRENCH, CalendarNames.ENGLISH), found)
    }

    @Test
    fun `as many days in English as in another language keep the new ones in English`() {
        val found = languagesOf("D MMMM YYYY", "23 décembre 2026", "22 December 2026")

        assertEquals(listOf(CalendarNames.ENGLISH, FakeCalendarLanguages.FRENCH), found)
    }

    @Test
    fun `a name two languages give to different months is read by the one that reads the other days`() {
        val settings = DailyNoteSettings("", "D MMMM YYYY", null)
        val notes = listOf("23 listopad 2026.md", "5 grudzień 2026.md").map { RelativePath(it) }
        val polish = settings.copy(languages = languages.of(notes, settings))

        assertEquals(
            listOf(
                CalendarDate(2026, 11, 23),
                listOf("23 październik 2026.md", "23 October 2026.md")
            ),
            listOf(
                dailyNotes.dateOf(notes.first(), polish),
                dailyNotes.pathsOf(CalendarDate(2026, 10, 23), polish).map { it.value }
            )
        )
    }

    @Test
    fun `short names are read with their dots or without, and new days are written alike`() {
        val settings = DailyNoteSettings("", "D MMM YYYY", null)

        val paths = listOf("3 déc 2026.md", "3 déc. 2026.md").map { note ->
            val found = settings.copy(languages = languages.of(listOf(RelativePath(note)), settings))
            dailyNotes.pathOf(CalendarDate(2026, 11, 4), found).value
        }

        assertEquals(listOf("4 nov 2026.md", "4 nov. 2026.md"), paths)
    }

    @Test
    fun `the number of a day is written with the mark the vault writes it with`() {
        val settings = DailyNoteSettings("", "Do MMMM YYYY", null)
        val notes = listOf("1er décembre 2026.md", "2 décembre 2026.md", "3 décembre 2026.md").map { RelativePath(it) }
        val french = settings.copy(languages = languages.of(notes, settings))

        assertEquals(
            listOf("1er janvier 2027.md", "9 janvier 2027.md"),
            listOf(1, 9).map { dailyNotes.pathOf(CalendarDate(2027, 1, it), french).value }
        )
    }

    private fun languagesOf(format: String, vararg names: String): List<CalendarNames> = languages.of(
        names.map { RelativePath(it + RelativePath.MARKDOWN_EXTENSION) },
        DailyNoteSettings("", format, null)
    )
}
