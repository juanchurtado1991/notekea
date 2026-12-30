package app.notekea.core.preferences.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.PropertyType
import app.notekea.core.notes.domain.frontmatter.PropertyValue

data class CustomProperty(
    val name: String,
    val type: PropertyType,
    val start: String? = null
) {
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
