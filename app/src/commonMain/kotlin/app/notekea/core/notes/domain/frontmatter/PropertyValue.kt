package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.CalendarDate

sealed interface PropertyValue {
    val texts: List<String>

    data class Text(val text: String) : PropertyValue {
        override val texts: List<String> get() = listOf(text)
    }

    data class Number(val text: String) : PropertyValue {
        override val texts: List<String> get() = listOf(text)
    }

    data class Checkbox(val isChecked: Boolean) : PropertyValue {
        override val texts: List<String> get() = listOf(isChecked.toString())
    }

    data class Date(val date: CalendarDate) : PropertyValue {
        override val texts: List<String> get() = listOf(date.iso)
    }

    data class Items(val items: List<String>) : PropertyValue {
        override val texts: List<String> get() = items
    }

    data class Other(val source: String) : PropertyValue {
        override val texts: List<String> get() = listOf(source)
    }
}
