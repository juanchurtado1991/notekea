package app.notekea.suggestions.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings

/**
 * The vault as the finders see it on [today]: its [notes] and their [texts], the [attachments] a link may point to,
 * where its daily notes are ([daily]), and the [templatesFolder], whose notes are left out (they are not the
 * person's notes yet).
 */
data class VaultLook(
    val notes: Collection<NoteEntry>,
    val texts: Map<RelativePath, NoteText>,
    val attachments: Collection<RelativePath>,
    val today: CalendarDate,
    val daily: DailyNoteSettings,
    val templatesFolder: String?
) {
    /** The notes the person wrote: the templates' left out. */
    val written: Collection<NoteEntry> = notes.filterNot { isTemplate(path = it.file.path) }

    /** Whether [path] is a template's: in the templates' folder. */
    fun isTemplate(path: RelativePath): Boolean {
        val folder = templatesFolder?.trim('/')?.takeIf { it.isNotEmpty() } ?: return false

        return path.value.startsWith(
            prefix = folder + RelativePath.SEPARATOR,
            ignoreCase = true
        )
    }
}
