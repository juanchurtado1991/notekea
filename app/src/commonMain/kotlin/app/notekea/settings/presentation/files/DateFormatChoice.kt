package app.notekea.settings.presentation.files

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.twoDigits

/** A daily note date format, shown by how today looks in it ([example], "13-11-2026") instead of "DD-MM-YYYY". */
data class DateFormatChoice(
    val format: String,
    val example: String
) {
    companion object {
        /** The formats offered, Obsidian's default first. */
        val FORMATS = listOf("YYYY-MM-DD", "DD-MM-YYYY", "MM-DD-YYYY", "YYYY.MM.DD", "DD.MM.YYYY", "YYYYMMDD")
        private const val MONTHS = 12
        private const val SAMPLE_DAY = 25
        private const val FOUR = 4

        /** [FORMATS] as [today] is written in each, plus [current] when it is none of them. */
        fun choicesOf(
            today: CalendarDate,
            current: String
        ): List<DateFormatChoice> = (FORMATS + current)
            .filter { it.isNotBlank() }
            .distinct()
            .map { format ->
                val isKnown = format in FORMATS

                // A day over 12 tells "25-11-2026" from "11-25-2026"; 03-04 and 04-03 read alike.
                val sample = if (today.day > MONTHS) today else today.copy(day = SAMPLE_DAY)

                val example = if (isKnown) {
                    written(format, sample)
                } else {
                    format
                }

                DateFormatChoice(format, example)
            }

        private fun written(format: String, date: CalendarDate): String = format
            .replace(
                oldValue = "YYYY",
                newValue = date.year.toString().padStart(FOUR, '0')
            ).replace(
                oldValue = "MM",
                newValue = date.month.twoDigits()
            ).replace(
                "DD",
                date.day.twoDigits()
            )
    }
}
