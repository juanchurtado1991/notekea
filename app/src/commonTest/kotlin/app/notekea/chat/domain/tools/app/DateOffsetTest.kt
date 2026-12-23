package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** A span before or after a written day, never the day itself. */
class DateOffsetTest {
    private val today = CalendarDate(2026, 11, 17)

    private fun dayOf(phrase: String): String? = DatePhrases
        .of(phrase, today)
        ?.let { DatePhrases.written(it) }

    @Test
    fun `a week before a written day is seven days before it, and the day alone is itself`() {
        assertEquals(
            listOf(
                "2026-03-27 (Friday)",
                "2026-04-06 (Monday)",
                "2026-05-03 (Sunday)",
                "2026-04-03 (Friday)"
            ),
            listOf(
                "una semana antes de 2026-04-03",
                "3 days after 2026-04-03",
                "a month after 2026-04-03",
                "2026-04-03"
            ).map { dayOf(it) }
        )
    }

    // T11: today is Tuesday 2026-11-17; these named the day a week on, the coming Friday and this day next month.
    @Test
    fun `a weekday of next week, the last one gone, and the end of next month are those days`() {
        assertEquals(
            listOf(
                "2026-11-27 (Friday)",
                "2026-11-27 (Friday)",
                "2026-11-13 (Friday)",
                "2026-11-13 (Friday)",
                "2026-12-31 (Thursday)",
                "2026-11-20 (Friday)"
            ),
            listOf(
                "friday next week",
                "el viernes de la próxima semana",
                "last friday",
                "el viernes pasado",
                "end of next month",
                "next friday"
            ).map { dayOf(it) }
        )
    }

    // The code review of 2026-12-01: "mañana" is also the morning, and "el viernes por la mañana" was tomorrow. A
    // weekday named is the day; a word that names another day beside it is not the day.
    @Test
    fun `a weekday in the morning is that weekday, and tomorrow morning is tomorrow`() {
        assertEquals(
            listOf("2026-11-20 (Friday)", "2026-11-18 (Wednesday)", "2026-11-18 (Wednesday)"),
            listOf(
                "el viernes por la mañana",
                "mañana por la mañana",
                "mañana miércoles"
            ).map { dayOf(it) }
        )
    }

    @Test
    fun `a time of day beside a day is no day of its own`() {
        assertEquals(
            listOf(
                "2026-11-17 (Tuesday)",
                "2026-11-17 (Tuesday)",
                "2026-11-17 (Tuesday)",
                "2026-11-16 (Monday)",
                "2026-11-19 (Thursday)",
                "2026-11-18 (Wednesday)",
                null,
                null
            ),
            listOf(
                "hoy por la mañana",
                "esta mañana",
                "esta misma mañana",
                "ayer por la mañana",
                "pasado mañana por la mañana",
                "la reunión de mañana",
                "a las 8 de la mañana",
                "cada mañana"
            ).map { dayOf(it) }
        )
    }
}
