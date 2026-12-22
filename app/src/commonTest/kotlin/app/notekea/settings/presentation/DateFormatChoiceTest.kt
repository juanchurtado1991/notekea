package app.notekea.settings.presentation

import app.notekea.core.domain.time.CalendarDate
import app.notekea.settings.presentation.files.DateFormatChoice
import kotlin.test.Test
import kotlin.test.assertEquals

/** A date format's example tells day from month, unlike "03-04-2026" on 3 April. */
class DateFormatChoiceTest {
    @Test
    fun `day first and month first are told apart whatever today is`() {
        val early = DateFormatChoice.choicesOf(
            CalendarDate(2026, 4, 3),
            ""
        )

        assertEquals(
            listOf("25-04-2026", "04-25-2026"),
            early
                .filter {
                    it.format == "DD-MM-YYYY" || it.format == "MM-DD-YYYY"
                }.map { it.example }
        )
    }
}
