package app.notekea.suggestions.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteSettings

/** The vault as the finders see it on [today]; notes in [templatesFolder] are left out. */
data class VaultLook(
    val notes: Collection<NoteEntry>,
    val texts: Map<RelativePath, NoteText>,
    val attachments: Collection<RelativePath>,
    val today: CalendarDate,
    val daily: DailyNoteSettings,
    val templatesFolder: String?
) {
    val written: Collection<NoteEntry> = notes.filterNot { isTemplate(it.file.path) }

    fun isTemplate(path: RelativePath): Boolean {
        val folder = templatesFolder?.trim('/')?.takeIf { it.isNotEmpty() } ?: return false

        return path.value.startsWith(
            folder + RelativePath.SEPARATOR,
            true
        )
    }
}
