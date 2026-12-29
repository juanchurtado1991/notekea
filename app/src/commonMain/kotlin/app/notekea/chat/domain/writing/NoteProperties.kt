package app.notekea.chat.domain.writing

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue

/** A note's properties as its frontmatter writes them, one `key: value` each, for the model to read. */
internal object NoteProperties {
    /** Those of [note] as text, each ending its line; empty with none. */
    fun linesOf(note: NoteEntry): String = of(note).joinToString("") { "$it\n" }

    fun of(note: NoteEntry): List<String> = note.metadata.properties.map { lineOf(it) }

    fun lineOf(property: NoteProperty): String {
        // An unread value's source already starts with its key: the model was shown "status: status: draft".
        val value = property.value

        return if (value is PropertyValue.Other) {
            value.source
        } else {
            "${property.key}: ${value.texts.joinToString()}"
        }
    }
}
