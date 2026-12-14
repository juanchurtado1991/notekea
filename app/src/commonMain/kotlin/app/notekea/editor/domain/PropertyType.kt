package app.notekea.editor.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/**
 * The types a custom property can have, each with the empty value it starts with; lists and checkboxes are only
 * read and edited, no longer made (the developer, 2026-12-14), and tags are a known property.
 */
enum class PropertyType {
    TEXT, NUMBER, DATE;

    /** The value a new property of this type starts with; a date starts on [today]. */
    fun emptyValue(today: CalendarDate): PropertyValue = when (this) {
        TEXT -> PropertyValue.Text(text = "")
        NUMBER -> PropertyValue.Number(text = ZERO)
        DATE -> PropertyValue.Date(date = today)
    }

    private companion object {
        const val ZERO = "0"
    }
}
