package app.notekea.feature.tree.data

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/** A list joins its items with a character no frontmatter item holds. */
internal class CachedPropertyCodec {

    fun encode(value: PropertyValue): Pair<String, String> = when (value) {
        is PropertyValue.Text -> {
            TEXT to value.text
        }

        is PropertyValue.Number -> {
            NUMBER to value.text
        }

        is PropertyValue.Checkbox -> {
            CHECKBOX to value.isChecked.toString()
        }

        is PropertyValue.Date -> {
            DATE to value.date.iso
        }

        is PropertyValue.Items -> {
            ITEMS to value.items.joinToString(ITEM_SEPARATOR)
        }

        is PropertyValue.Other -> {
            OTHER to value.source
        }
    }

    fun decode(key: String, type: String, value: String): NoteProperty = NoteProperty(key, valueOf(type, value))

    private fun valueOf(type: String, value: String): PropertyValue = when (type) {
        NUMBER -> {
            PropertyValue.Number(value)
        }

        CHECKBOX -> {
            PropertyValue.Checkbox(value.toBoolean())
        }

        DATE -> {
            CalendarDate
                .ofExactIso(value)
                ?.let { PropertyValue.Date(it) } ?: PropertyValue.Text(value)
        }

        ITEMS -> {
            PropertyValue.Items(itemsOf(value))
        }

        OTHER -> {
            PropertyValue.Other(value)
        }

        else -> {
            PropertyValue.Text(value)
        }
    }

    private fun itemsOf(value: String): List<String> = if (value.isEmpty()) {
        emptyList()
    } else {
        value.split(ITEM_SEPARATOR)
    }

    private companion object {
        const val CHECKBOX = "checkbox"
        const val DATE = "date"
        const val ITEMS = "items"
        const val ITEM_SEPARATOR = "\u001F"
        const val NUMBER = "number"
        const val OTHER = "other"
        const val TEXT = "text"
    }
}
