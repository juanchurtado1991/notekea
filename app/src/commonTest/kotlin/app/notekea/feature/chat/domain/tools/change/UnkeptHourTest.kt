package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.tools.app.DatePhrases
import kotlin.test.Test
import kotlin.test.assertEquals

class UnkeptHourTest {
    private fun isTold(time: String, text: String): Boolean {
        val task = ActionStep(ActionKind.ADD_TASK, text = text, due = "2026-12-09")
        return UnkeptHour.toldOf(time, listOf(task), DatePhrases.spokenIn(null), CalendarDate(2026, 12, 8)) != null
    }

    private fun areTold(vararg asked: Pair<String, String>): List<Boolean> =
        asked.map { (time, text) -> isTold(time, text) }

    @Test
    fun `an hour written another way is in the task`() {
        assertEquals(
            List(8) { false },
            areTold(
                "tomorrow at 5 pm" to "Call Ana at 17:00",
                "mañana a las 9:00" to "Llamar a Ana a las 9",
                "mañana a las 5 de la tarde" to "Llamar a Ana (17:00)",
                "tomorrow at 12 am" to "Call Ana at 0:00",
                "mañana a las 5:30 p. m." to "Llamar a Ana a las 17.30",
                "mañana a las 5 menos cuarto" to "Llamar a Ana a las 4:45",
                "2026-12-09 halb 5" to "Ana anrufen, 16:30 Uhr",
                "amanhã às 17h30" to "Ligar à Ana às 17:30"
            )
        )
    }

    @Test
    fun `another time of the day is not the hour asked`() {
        assertEquals(
            List(6) { true },
            areTold(
                "tomorrow at 5 pm" to "Call Ana at 5 am",
                "tomorrow at 9:30" to "Call Ana at 9",
                "tomorrow at 10" to "Call Ana at 9",
                "mañana a las 5" to "Llamar a Ana a las 6:15",
                "2026-12-09 um 17 Uhr" to "Ana um 5:00 am anrufen",
                "amanhã às 17h30" to "Ligar à Ana"
            )
        )
    }

    @Test
    fun `an hour equal to the number of the day is an hour, and the day said by its number is none`() {
        assertEquals(
            listOf(true, true, true, true, false, false, false),
            areTold(
                "tomorrow at 9" to "Call Ana",
                "mañana, día 9, a las 9" to "Llamar a Ana",
                "2026-12-09 um 9 Uhr" to "Ana anrufen",
                "tomorrow at 9" to "Call Ana on 2026-12-09",
                "el miércoles 9" to "Llamar a Ana",
                "Wednesday the 9th" to "Call Ana",
                "the 9th, Wednesday" to "Call Ana"
            )
        )
    }
}
