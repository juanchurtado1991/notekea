package app.notekea.feature.settings.presentation

import app.notekea.core.common.time.CalendarDate
import app.notekea.feature.settings.presentation.files.DateFormatChoice
import kotlin.test.Test
import kotlin.test.assertEquals

class DateFormatChoiceTest {
    @Test
    fun `day first and month first are told apart whatever today is`() {
        val early = DateFormatChoice.choicesOf(CalendarDate(2026, 4, 3), "")

        assertEquals(
            listOf("25-04-2026", "04-25-2026"),
            early
                .filter {
                    it.format == "DD-MM-YYYY" || it.format == "MM-DD-YYYY"
                }.map { it.example }
        )
    }
}
