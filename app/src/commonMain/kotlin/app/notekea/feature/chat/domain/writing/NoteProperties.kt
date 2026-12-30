package app.notekea.feature.chat.domain.writing

import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue

internal object NoteProperties {
    fun linesOf(note: NoteEntry): String = of(note).joinToString("") { "$it\n" }

    fun of(note: NoteEntry): List<String> = note.metadata.properties.map { lineOf(it) }

    fun lineOf(property: NoteProperty): String {
        // An unread value's source already starts with its key.
        val value = property.value

        return if (value is PropertyValue.Other) {
            value.source
        } else {
            "${property.key}: ${value.texts.joinToString()}"
        }
    }
}
