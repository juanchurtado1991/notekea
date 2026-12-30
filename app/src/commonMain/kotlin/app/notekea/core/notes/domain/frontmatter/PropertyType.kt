package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.common.time.CalendarDate

enum class PropertyType {
    TEXT,
    NUMBER,
    DATE;

    fun emptyValue(today: CalendarDate): PropertyValue = when (this) {
        TEXT -> PropertyValue.Text("")
        NUMBER -> PropertyValue.Number(ZERO)
        DATE -> PropertyValue.Date(today)
    }

    private companion object {
        const val ZERO = "0"
    }
}
