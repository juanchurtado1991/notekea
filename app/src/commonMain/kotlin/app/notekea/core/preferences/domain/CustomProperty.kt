package app.notekea.core.preferences.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/**
 * A property the person made in Settings → Properties: its [name] and [type], offered by "Add property", and the
 * [start] every new note gives it (null: new notes leave it out; the developer, 2026-12-14).
 */
data class CustomProperty(
    val name: String,
    val type: PropertyType,
    val start: String? = null
) {
    /** The value a new note gives it: the text or number chosen, a date the day it is made ([today]). */
    fun startValue(today: CalendarDate): PropertyValue = when (type) {
        PropertyType.TEXT -> {
            PropertyValue.Text(text = start.orEmpty())
        }

        PropertyType.NUMBER -> {
            start?.takeIf { it.isNotBlank() }
                ?.let { PropertyValue.Number(text = it) }
                ?: type.emptyValue(today = today)
        }

        PropertyType.DATE -> {
            type.emptyValue(today = today)
        }
    }
}
