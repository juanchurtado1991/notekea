package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.CalendarDate

sealed interface PropertyValue {
    /** What it says: one text for a single value, one for each item of a list. */
    val texts: List<String>

    data class Text(val text: String) : PropertyValue {
        override val texts: List<String> get() = listOf(text)
    }

    /** Kept as written (`3`, `-1.5`). */
    data class Number(val text: String) : PropertyValue {
        override val texts: List<String> get() = listOf(text)
    }

    data class Checkbox(val isChecked: Boolean) : PropertyValue {
        override val texts: List<String> get() = listOf(isChecked.toString())
    }

    data class Date(val date: CalendarDate) : PropertyValue {
        override val texts: List<String> get() = listOf(date.iso)
    }

    /** Block (`- a`) or inline (`[a, b]`); tags, aliases and CSS classes are always lists. */
    data class Items(val items: List<String>) : PropertyValue {
        override val texts: List<String> get() = items
    }

    /** Anything the form does not edit (nested values, multi-line text): shown as written, edited in the source. */
    data class Other(val source: String) : PropertyValue {
        override val texts: List<String> get() = listOf(source)
    }
}
