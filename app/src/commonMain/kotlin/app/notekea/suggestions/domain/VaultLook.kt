package app.notekea.suggestions.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.Templates

data class VaultLook(
    val notes: Collection<NoteEntry>,
    val texts: Map<RelativePath, NoteText>,
    val attachments: Collection<RelativePath>,
    val today: CalendarDate,
    val daily: DailyNoteSettings,
    val templatesFolder: String?
) {
    val written: Collection<NoteEntry> = notes.filterNot { Templates().isTemplate(it.file.path, templatesFolder) }

    val resolver: LinkResolver by lazy { LinkResolver(notes.map { it.file.path }, attachments) }

    val byFolder: Map<RelativePath, List<NoteEntry>> by lazy {
        written
            .mapNotNull { note ->
                note.file.path.parent
                    ?.takeUnless { it.isRoot }
                    ?.let { it to note }
            }.groupBy({ it.first }, { it.second })
    }

    private val dailyNotes = DailyNotes()

    fun dayOf(path: RelativePath): CalendarDate? = dailyNotes.dateOf(path, daily)
}
