package app.notekea.core.domain.time

import kotlin.test.Test
import kotlin.test.assertEquals

class MomentFormatTest {
    private val format = MomentFormat()
    private val moment = LocalMoment(
        CalendarDate(2026, 10, 3),
        14,
        5
    )

    @Test
    fun `dates are written with Obsidian's Moment tokens, bracketed text as it is`() {
        assertEquals(
            listOf(
                "2026-10-03",
                "Saturday, October 3rd 2026",
                "2026/10/2026-10-03",
                "26 Q4 Oct 3 Sat Sa 6",
                "Week 40 of 2026, day 276",
                "14:05 2:05 PM pm 02",
                "[YYYY] 2026"
            ),
            listOf(
                "YYYY-MM-DD",
                "dddd, MMMM Do YYYY",
                "YYYY/MM/YYYY-MM-DD",
                "YY [Q]Q MMM D ddd dd d",
                "[Week] W [of] GGGG, [day] DDD",
                "HH:mm h:mm A a hh",
                "[[YYYY]] YYYY"
            ).map { format.format(moment, it) }
        )
    }

    @Test
    fun `ordinals follow English, the teens included`() {
        assertEquals(
            listOf("1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "21st", "22nd", "23rd", "31st"),
            listOf(1, 2, 3, 4, 11, 12, 13, 21, 22, 23, 31).map {
                format.format(
                    LocalMoment(
                        CalendarDate(2026, 1, it)
                    ),
                    "Do"
                )
            }
        )
    }

    @Test
    fun `a name is read back as the date it was written from, and only then`() {
        val date = CalendarDate(2026, 10, 3)

        assertEquals(
            listOf(date, date, date, date, null, null, null, null),
            listOf(
                "2026-10-03" to "YYYY-MM-DD",
                "Saturday, October 3rd 2026" to "dddd, MMMM Do YYYY",
                "2026/10/2026-10-03" to "YYYY/MM/YYYY-MM-DD",
                "03 Oct 26" to "DD MMM YY",
                "2026-10-3" to "YYYY-MM-DD",
                "Monday, October 3rd 2026" to "dddd, MMMM Do YYYY",
                "2026-02-30" to "YYYY-MM-DD",
                "Shopping list" to "YYYY-MM-DD"
            ).map { (text, pattern) -> format.parseDate(text, pattern) }
        )
    }

    @Test
    fun `a date is written and read with the names of the language it is given`() {
        val french = MomentFormat(FakeCalendarLanguages.FRENCH)
        val christmas = CalendarDate(2026, 12, 25)

        assertEquals(
            listOf("vendredi 25 décembre 2026", christmas, null),
            listOf(
                french.format(LocalMoment(christmas), "dddd D MMMM YYYY"),
                french.parseDate("vendredi 25 décembre 2026", "dddd D MMMM YYYY"),
                french.parseDate("jeudi 25 décembre 2026", "dddd D MMMM YYYY")
            )
        )
    }

    @Test
    fun `a name is read whatever its case and however its accents are written`() {
        val french = MomentFormat(FakeCalendarLanguages.FRENCH)

        assertEquals(
            listOf(CalendarDate(2026, 12, 25), CalendarDate(2026, 12, 25)),
            listOf("25 Décembre 2026", "25 de\u0301cembre 2026").map { french.parseDate(it, "D MMMM YYYY") }
        )
    }

    // Obsidian in Arabic, Persian or Kurdish writes the format's "," as "،".
    @Test
    fun `a mark of the format is read as any mark of punctuation, never as the bar between folders`() {
        val date = CalendarDate(2026, 10, 3)

        assertEquals(
            listOf(date, date, null, null),
            listOf(
                "Saturday، October 3rd 2026" to "dddd, MMMM Do YYYY",
                "2026.10.03" to "YYYY-MM-DD",
                "2026/10/03" to "YYYY-MM-DD",
                "2026-10-03" to "YYYY/MM/DD"
            ).map { (text, pattern) -> format.parseDate(text, pattern) }
        )
    }

    // The review of the word lists: a day in Arabic, Persian or Hindi was read as no day.
    @Test
    fun `a date is read in the digits of any script, and written in those of the names given`() {
        val christmas = CalendarDate(2026, 12, 25)
        val names = listOf("٢٠٢٦-١٢-٢٥", "۲۰۲۶-۱۲-۲۵", "२०२६-१२-२५", "২০২৬-১২-২৫")

        val written = names.map { name ->
            MomentFormat(CalendarNames.ENGLISH.copy(zero = ScriptDigits.zeroOf(name.first()) ?: '0'))
                .format(LocalMoment(christmas), "YYYY-MM-DD")
        }

        assertEquals(
            List(names.size) { christmas } to names,
            names.map { format.parseDate(it, "YYYY-MM-DD") } to written
        )
    }

    // "gggg-[W]ww", as weekly notes are named, was written "gggg-Www".
    @Test
    fun `the weeks of English start on Sunday, the ISO ones on Monday, and hours count from 1 when asked`() {
        val written = listOf("2026-12-26", "2026-12-27", "2027-01-03", "2028-01-01").map { day ->
            val date = requireNotNull(CalendarDate.ofIso(day))
            format.format(LocalMoment(date, 0, 5), "gggg gg ww w e, GGGG GG WW E, k kk")
        }

        assertEquals(
            listOf(
                "2026 26 52 52 6, 2026 26 52 6, 24 24",
                "2027 27 01 1 0, 2026 26 52 7, 24 24",
                "2027 27 02 2 0, 2026 26 53 7, 24 24",
                "2028 28 01 1 6, 2027 27 52 6, 24 24"
            ),
            written
        )
    }
}
