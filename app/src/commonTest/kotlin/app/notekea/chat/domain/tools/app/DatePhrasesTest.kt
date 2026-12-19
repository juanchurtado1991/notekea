package app.notekea.chat.domain.tools.app

import app.notekea.core.domain.time.CalendarDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DatePhrasesTest {
    @Test
    fun `a count beyond any calendar is no day, and one within it still is`() {
        val today = CalendarDate(year = 2026, month = 12, day = 8)

        assertEquals(
            expected = listOf(
                null,
                null,
                CalendarDate(year = 2300, month = 12, day = 8),
                CalendarDate(year = 2026, month = 11, day = 8)
            ),
            actual = listOf(
                "in 99999999999 days",
                "99999999999 years ago",
                "in 274 years",
                "1 month ago"
            ).map { DatePhrases.of(phrase = it, today = today) }
        )
    }
}
