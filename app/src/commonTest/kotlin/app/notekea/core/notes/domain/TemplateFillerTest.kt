package app.notekea.core.notes.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.notes.domain.templates.TemplateFiller
import app.notekea.core.notes.domain.templates.Templates
import kotlin.test.Test
import kotlin.test.assertEquals

/** Template variables as Obsidian's Templates and Daily notes plugins fill them in. */
class TemplateFillerTest {
    @Test
    fun `date, time and title are filled in in any case, with their own formats, and other braces stay`() {
        val moment = LocalMoment(
            CalendarDate(2026, 10, 26),
            8,
            30
        )

        assertEquals(
            "# 2026-10-26 (Monday)\nStarted at 08:30, 8 AM\nNote: 2026-10-26\n{{unknown}} 2026-10-26",
            TemplateFiller().fill(
                "# {{date}} ({{date:dddd}})\nStarted at {{time}}, {{time:h A}}\nNote: {{title}}\n" +
                    "{{unknown}} {{ DATE }}",
                moment,
                "2026-10-26",
                "YYYY-MM-DD"
            )
        )
    }

    @Test
    fun `the time takes the template settings' format, and a variable's own format wins`() {
        val moment = LocalMoment(
            CalendarDate(2026, 10, 27),
            14,
            5
        )

        assertEquals(
            "27/10/2026 2:05 PM 14:05",
            TemplateFiller().fill(
                "{{date}} {{time}} {{time:HH:mm}}",
                moment,
                "Plan",
                "DD/MM/YYYY",
                "h:mm A"
            )
        )
    }

    // "{{date:Mo}}" was written "10o", and "{{date:LL}}" "LL", as if that were the date.
    @Test
    fun `a format Notekea does not know how to write leaves the variable as it is`() {
        val text = "{{date:Mo}} {{time:LT}} {{date:YYYY [Lo]}}"
        val moment = LocalMoment(CalendarDate(2026, 10, 27), 14, 5)

        assertEquals(
            "{{date:Mo}} {{time:LT}} 2026 Lo",
            TemplateFiller().fill(text, moment, "Plan", "YYYY-MM-DD")
        )
    }
}
