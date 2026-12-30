package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.time.CalendarDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DateOffsetTest {
    private val today = CalendarDate(2026, 11, 17)
    private val phrases = DatePhrases.spokenIn(null)

    private fun dayOf(phrase: String): String? = phrases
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

    @Test
    fun `a span is counted from any day it names`() {
        assertEquals(
            listOf(
                "2026-12-08 (Tuesday)",
                "2026-11-12 (Thursday)",
                "2026-12-24 (Thursday)",
                "2026-11-18 (Wednesday)"
            ),
            listOf(
                "three weeks from today",
                "5 days before November 17",
                "dos semanas después del 10 de diciembre",
                "un día después de hoy"
            ).map { dayOf(it) }
        )
    }

    @Test
    fun `a span added to a day or taken from it is counted, for a tool`() {
        val asked = listOf(
            "2026-11-25 + 7 days",
            "mañana + 8 días",
            "2026-11-17 - 2 weeks",
            "20 de noviembre + 1 mes",
            "the visit + 2 days"
        )

        assertEquals(
            listOf("2026-12-02", "2026-11-26", "2026-11-03", "2026-12-20", null),
            asked.map { phrases.whole(it, today)?.iso }
        )
    }

    @Test
    fun `a phrase that counts beyond what is read names no day for a tool, and one read whole does`() {
        val counting = listOf(
            "four weeks from today",
            "a fortnight after today",
            "today + 10",
            "cinco semanas desde mañana",
            "la semana antes del viernes",
            "the 5th of next month",
            "el 8 de mayo del próximo año",
            "five weeks after the week of 2026-12-07"
        )

        val whole = listOf(
            "el día 20 de noviembre",
            "the day after tomorrow",
            "end of next month",
            "fin de año",
            "el viernes de la próxima semana",
            "before Friday",
            "mañana a las 9",
            "in 2 weeks",
            "a week after 2026-11-20",
            "el mes que viene",
            "3 de marzo de este año",
            "week of 2026-12-07"
        )

        assertEquals(List(counting.size) { null }, counting.map { phrases.whole(it, today) })
        assertEquals(whole.map { phrases.of(it, today) }, whole.map { phrases.whole(it, today) })
        assertEquals(false, null in whole.map { phrases.whole(it, today) })
    }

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

    @Test
    fun `an hour, a word that ends like another and two days ago are read as what they say`() {
        assertEquals(
            listOf(
                "2026-11-20 (Friday)",
                "2026-11-13 (Friday)",
                "2026-11-15 (Sunday)",
                "2026-11-15 (Sunday)",
                "2026-11-03 (Tuesday)",
                "2026-11-19 (Thursday)"
            ),
            listOf(
                "Friday at half past three",
                "this past Friday",
                "the day before yesterday",
                "anteayer",
                "seen 2 weeks ago",
                "jueves, pasado mañana"
            ).map { dayOf(it) }
        )
    }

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
                null
            ),
            listOf(
                "hoy por la mañana",
                "esta mañana",
                "esta misma mañana",
                "ayer por la mañana",
                "pasado mañana por la mañana",
                "la reunión de mañana",
                "a las 8 de la mañana"
            ).map { dayOf(it) }
        )
    }
}
