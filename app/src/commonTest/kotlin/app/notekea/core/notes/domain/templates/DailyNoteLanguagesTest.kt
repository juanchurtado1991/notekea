package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.FakeCalendarLanguages
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

/** The language of a vault's daily notes, told by the notes alone. */
class DailyNoteLanguagesTest {
    private val platform = FakeCalendarLanguages(
        listOf(
            FakeCalendarLanguages.CATALAN,
            FakeCalendarLanguages.CROATIAN,
            FakeCalendarLanguages.FRENCH,
            FakeCalendarLanguages.POLISH,
            FakeCalendarLanguages.SPANISH
        )
    )
    private val languages = DailyNoteLanguages(platform)
    private val dailyNotes = DailyNotes()

    @Test
    fun `a vault with no day yet, or a format without names, asks for no language and stays as it is`() {
        val found = listOf(
            languagesOf("dddd D MMMM YYYY", "Shopping list"),
            languagesOf("dddd D MMMM YYYY"),
            languagesOf("YYYY-MM-DD", "mercredi 23 décembre 2026")
        )

        assertEquals(List(3) { listOf(CalendarNames.ENGLISH) } to 0, found to platform.askedCount)
    }

    // The second review of the word lists: English won over the computer's language where both read every note.
    @Test
    fun `days English and the computer's language both read are followed by one in the computer's`() {
        val german = FakeCalendarLanguages.GERMAN
        val british = CalendarNames.ENGLISH.copy(shortMonths = german.shortMonths, ordinals = null)
        val december = CalendarDate(2026, 12, 1)
        val alike = listOf("3 November 2026", "4 November 2026")

        val found = listOf(null, german, FakeCalendarLanguages.FRENCH).map { computer ->
            platform.computer = computer
            newNamesOf("D MMMM YYYY", alike, december).single()
        }

        platform.computer = german
        val withOctober = newNamesOf("D MMMM YYYY", alike + "5 October 2026", december)
        val empty = newNamesOf("D MMMM YYYY", emptyList(), december)
        platform.computer = british
        val inEnglish = newNamesOf("D MMM YYYY", listOf("3 Nov 2026"), december)
        platform.computer = german.copy(months = german.months.map { it.lowercase() })

        val byCapitals = listOf(alike, listOf("3 november 2026"))
            .map { names -> newNamesOf("D MMMM YYYY", names, december).single() }

        assertEquals(
            listOf(
                listOf("1 December 2026", "1 Dezember 2026", "1 December 2026"),
                listOf("1 December 2026"),
                listOf("1 December 2026"),
                listOf("1 Dec 2026"),
                listOf("1 December 2026", "1 dezember 2026")
            ),
            listOf(found, withOctober, empty, inEnglish, byCapitals)
        )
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
        // The last path is read first: the name two languages give, before any other day says which one it is.
        val notes = listOf("23 listopad 2026.md", "15 grudzień 2026.md").map { RelativePath(it) }
        val polish = languages.of(notes, settings)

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
            val found = languages.of(listOf(RelativePath(note)), settings)
            dailyNotes.pathOf(CalendarDate(2026, 11, 4), found).value
        }

        assertEquals(listOf("4 nov 2026.md", "4 nov. 2026.md"), paths)
    }

    @Test
    fun `the number of a day is written with the mark the vault writes it with`() {
        val settings = DailyNoteSettings("", "Do MMMM YYYY", null)
        val notes = listOf("1er décembre 2026.md", "2 décembre 2026.md", "3 décembre 2026.md").map { RelativePath(it) }
        val french = languages.of(notes, settings)

        assertEquals(
            listOf("1er janvier 2027.md", "9 janvier 2027.md"),
            listOf(1, 9).map { dailyNotes.pathOf(CalendarDate(2027, 1, it), french).value }
        )
    }

    // The review of the word lists: "1er" alone gave "2er", and "4th Dezember" put English marks after German names.
    @Test
    fun `a mark is learned from several days of the language's own, never from one or from another language`() {
        val found = listOf(
            newNamesOf("Do MMMM YYYY", listOf("1er décembre 2026"), JANUARY_FIRST, JANUARY_SECOND),
            newNamesOf("Do MMMM YYYY", listOf("3. décembre 2026", "4. décembre 2026"), JANUARY_SECOND),
            newNamesOf("Do MMMM YYYY", listOf("4th décembre 2026", "5th décembre 2026", "6 mai 2026"), JANUARY_SECOND)
        )

        assertEquals(
            listOf(listOf("1er janvier 2027", "2 janvier 2027"), listOf("2. janvier 2027"), listOf("2 janvier 2027")),
            found
        )
    }

    @Test
    fun `a listed note is its day's, though its name mixes two languages, unless languages disagree on the day`() {
        val names = listOf("4th décembre 2026", "23 listopad 2026")

        val found = languages.of(
            names.map { RelativePath(it + RelativePath.MARKDOWN_EXTENSION) },
            DailyNoteSettings("", "Do MMMM YYYY", null)
        )

        assertEquals(mapOf(CalendarDate(2026, 12, 4) to RelativePath("4th décembre 2026.md")), found.days)
    }

    // Of "octubre" alone, Catalan came before Spanish, and November was "novembre".
    @Test
    fun `languages that read the vault alike write a day they name alike, and English writes the others`() {
        val names = listOf("23 octubre 2026")
        val tied = newNamesOf("D MMMM YYYY", names, OCTOBER, NOVEMBER)
        platform.computer = FakeCalendarLanguages.SPANISH
        val computers = newNamesOf("D MMMM YYYY", names, OCTOBER, NOVEMBER)
        platform.computer = FakeCalendarLanguages.FRENCH
        val others = newNamesOf("D MMMM YYYY", names, OCTOBER, NOVEMBER)

        assertEquals(
            listOf(
                listOf("24 octubre 2026", "4 November 2026"),
                listOf("24 octubre 2026", "4 noviembre 2026"),
                listOf("24 octubre 2026", "4 November 2026")
            ),
            listOf(tied, computers, others)
        )
    }

    // The review of the word lists: a name in Arabic digits taught nothing, so today's was "26 December 2026".
    @Test
    fun `a new note is written in the digits the vault's days are in, with names or without`() {
        val arabicDigits = FakeCalendarLanguages.FRENCH.copy(zero = '٠')
        val french = MomentFormat(arabicDigits).format(LocalMoment(JANUARY_FIRST), "Do MMMM YYYY")

        assertEquals(
            listOf(
                listOf("١ janvier ٢٠٢٧", "٢ janvier ٢٠٢٧"),
                listOf("٢٠٢٧-٠١-٠٢"),
                listOf("2027-01-02")
            ),
            listOf(
                listOf(french) + newNamesOf("Do MMMM YYYY", listOf(french), JANUARY_SECOND),
                newNamesOf("YYYY-MM-DD", listOf("٢٠٢٦-١٢-٢٥"), JANUARY_SECOND),
                newNamesOf("YYYY-MM-DD", listOf("2026-12-24", "2026-12-25", "٢٠٢٦-١٢-٢٦"), JANUARY_SECOND)
            )
        )
    }

    // The review of the word lists: one more note that only starts like a day hid that the days are the computer's.
    @Test
    fun `a note that names no day after a date is no day in any language, and changes nothing`() {
        platform.computer = FakeCalendarLanguages.GERMAN
        val days = listOf("2026 3 November", "2026 4 November")

        val found = listOf(days, days + "2026 5 Meeting with Ana")
            .map { newNamesOf("YYYY D MMMM", it, CalendarDate(2026, 12, 1)).single() }

        assertEquals(listOf("2026 1 Dezember", "2026 1 Dezember"), found)
    }

    @Test
    fun `a note of a day with the format's own marks is the day's before one with others`() {
        val notes = listOf("28-12-2026", "28.12.2026", "27-12-2026").map { RelativePath("$it.md") }
        val found = languages.of(notes, DailyNoteSettings("", "DD.MM.YYYY", null))

        assertEquals(
            mapOf(CalendarDate(2026, 12, 28) to notes[1], CalendarDate(2026, 12, 27) to notes[2]),
            found.days
        )
    }

    @Test
    fun `a note whose numbers are a day's and whose names nobody reads is unclear, and a day read is not`() {
        val formats = mapOf(
            "D MMMM YYYY" to listOf("31 جوان 2026", "23 décembre 2026", "Ideas"),
            "YYYY-MM-DD dddd" to listOf("2026-12-28 Reunión con Ana"),
            "YYYY-MM-DD" to listOf("2026-12-28 Reunión con Ana", "2026 12 29")
        )

        val found = formats.map { (format, names) ->
            val notes = names.map { RelativePath("$it.md") }
            languages.of(notes, DailyNoteSettings("", format, null)).unclear.mapKeys { it.key.iso }
        }

        val june = RelativePath("31 جوان 2026.md")

        assertEquals(
            listOf(
                listOf("01", "03", "05", "07", "08", "10", "12").associate { "2026-$it-31" to listOf(june) },
                mapOf("2026-12-28" to listOf(RelativePath("2026-12-28 Reunión con Ana.md"))),
                mapOf("2026-12-29" to listOf(RelativePath("2026 12 29.md")))
            ),
            found
        )
    }

    private fun languagesOf(format: String, vararg names: String): List<CalendarNames> {
        val settings = DailyNoteSettings("", format, null)
        val found = languages.of(names.map { RelativePath(it + RelativePath.MARKDOWN_EXTENSION) }, settings)
        return found.languages
    }

    // The new note of each of [days], in a vault with the notes [names].
    private fun newNamesOf(format: String, names: List<String>, vararg days: CalendarDate): List<String> {
        val settings = DailyNoteSettings("", format, null)
        val found = languages.of(names.map { RelativePath(it + RelativePath.MARKDOWN_EXTENSION) }, settings)
        return days.map { dailyNotes.pathOf(it, found).nameWithoutExtension }
    }

    // Sunday 2026-12-27 is of week 52 in Spanish and of week 1 in English: a format of weeks asked for no language.
    @Test
    fun `days named with their week tell the language, which fills the week of a template`() {
        platform.computer = FakeCalendarLanguages.SPANISH
        val found = languages.of(
            listOf(RelativePath("2026-12-20 W51.md")),
            DailyNoteSettings("", "YYYY-MM-DD [W]ww", null)
        )

        val sunday = LocalMoment(CalendarDate(2026, 12, 27))
        assertEquals("52", TemplateFiller().fillAsDays("{{date:ww}}", sunday, "Plan", found))
    }

    private companion object {
        val JANUARY_FIRST = CalendarDate(2027, 1, 1)
        val JANUARY_SECOND = CalendarDate(2027, 1, 2)
        val OCTOBER = CalendarDate(2026, 10, 24)
        val NOVEMBER = CalendarDate(2026, 11, 4)
    }
}
