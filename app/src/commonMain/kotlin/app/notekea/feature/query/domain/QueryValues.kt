package app.notekea.feature.query.domain

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.PropertyValue

internal class QueryValues {
    // YAML also writes nothing as `null` or `~`, which the frontmatter reads as text.
    fun isEmpty(value: PropertyValue?): Boolean = value == null || value.texts.all { isNothing(it) }

    fun isDate(value: PropertyValue): Boolean = when (value) {
        is PropertyValue.Date -> true
        is PropertyValue.Text -> dateOf(text = value.text) != null
        else -> false
    }

    fun compare(value: PropertyValue, other: String): Int? = when (value) {
        is PropertyValue.Number -> {
            other.toDoubleOrNull()?.let { value.text.toDoubleOrNull()?.compareTo(it) }
        }

        is PropertyValue.Date -> {
            dateOf(other)?.let { value.date.compareTo(it) }
        }

        is PropertyValue.Text -> {
            dateOf(value.text)?.let { day ->
                dateOf(other)?.let { day.compareTo(it) }
            }
        }

        else -> {
            null
        }
    }

    private fun isNothing(text: String): Boolean {
        val trimmed = text.trim()
        return trimmed.isEmpty() || trimmed.lowercase() in NOTHING
    }

    private fun dateOf(text: String): CalendarDate? {
        val trimmed = text.trim()
        val day = if (TIMED.matches(trimmed)) trimmed.take(ISO_DATE_LENGTH) else trimmed
        return CalendarDate.ofExactIso(day)
    }

    private companion object {
        const val ISO_DATE_LENGTH = 10
        val TIMED = Regex("${CalendarDate.ISO_PATTERN}[Tt ]\\d{2}:\\d{2}.*")
        val NOTHING = setOf("null", "~")
    }
}
