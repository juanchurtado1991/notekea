package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.CalendarDate

/**
 * Types a custom property can be created with; lists and checkboxes are only read and edited, and tags are a known
 * property.
 */
enum class PropertyType {
    TEXT,
    NUMBER,
    DATE;

    /** A date starts on [today]. */
    fun emptyValue(today: CalendarDate): PropertyValue = when (this) {
        TEXT -> PropertyValue.Text("")
        NUMBER -> PropertyValue.Number(ZERO)
        DATE -> PropertyValue.Date(today)
    }

    private companion object {
        const val ZERO = "0"
    }
}
