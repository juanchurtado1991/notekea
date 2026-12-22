package app.notekea.core.preferences.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/** [start] is the value every new note gives it; null leaves it out of new notes. */
data class CustomProperty(
    val name: String,
    val type: PropertyType,
    val start: String? = null
) {
    /** The text or number chosen, or [today] for a date. */
    fun startValue(today: CalendarDate): PropertyValue = when (type) {
        PropertyType.TEXT -> {
            PropertyValue.Text(start.orEmpty())
        }

        PropertyType.NUMBER -> {
            start
                ?.takeIf { it.isNotBlank() }
                ?.let { PropertyValue.Number(it) }
                ?: type.emptyValue(today)
        }

        PropertyType.DATE -> {
            type.emptyValue(today)
        }
    }
}
