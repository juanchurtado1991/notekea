package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DatePhrasesTest {
    @Test
    fun `a count beyond any calendar is no day, and one within it still is`() {
        val today = CalendarDate(2026, 12, 8)

        assertEquals(
            listOf(
                null,
                null,
                CalendarDate(2300, 12, 8),
                CalendarDate(2026, 11, 8)
            ),
            listOf(
                "in 99999999999 days",
                "99999999999 years ago",
                "in 274 years",
                "1 month ago"
            ).map { DatePhrases.of(it, today) }
        )
    }
}
