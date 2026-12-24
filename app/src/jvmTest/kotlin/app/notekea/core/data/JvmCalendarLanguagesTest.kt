package app.notekea.core.data

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The real names of the JDK's languages, those the packaged app carries in `jdk.localedata`. */
class JvmCalendarLanguagesTest {
    private val languages = JvmCalendarLanguages(Locale.JAPAN).all().flatten()

    @Test
    fun `days are read in the languages of the world, a month named otherwise beside a day too`() {
        val christmas = CalendarDate(2026, 12, 25)

        val unread = listOf(
            "vendredi 25 décembre 2026",
            "Freitag 25 Dezember 2026",
            "viernes 25 diciembre 2026",
            "пятница 25 декабря 2026",
            "piątek 25 grudnia 2026",
            "Cuma 25 Aralık 2026"
        ).filter { name ->
            languages.none { MomentFormat(it).parseDate(name, "dddd D MMMM YYYY") == christmas }
        }

        assertEquals(emptyList(), unread)
    }

    @Test
    fun `the computer's language comes first and no language names two months alike`() {
        val today = LocalMoment(CalendarDate(2026, 12, 25))

        assertEquals("金曜日", MomentFormat(languages.first()).format(today, "dddd"))
        assertTrue(languages.all { it.months.distinct().size == 12 && it.weekdays.distinct().size == 7 })
    }
}
