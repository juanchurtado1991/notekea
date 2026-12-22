package app.notekea.suggestions.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.Templates

/** The vault as the finders see it on [today]; notes in [templatesFolder] are left out. */
data class VaultLook(
    val notes: Collection<NoteEntry>,
    val texts: Map<RelativePath, NoteText>,
    val attachments: Collection<RelativePath>,
    val today: CalendarDate,
    val daily: DailyNoteSettings,
    val templatesFolder: String?
) {
    val written: Collection<NoteEntry> = notes.filterNot { Templates().isTemplate(it.file.path, templatesFolder) }

    /** What the notes' links lead to, as a click follows them. */
    val resolver: LinkResolver by lazy { LinkResolver(notes.map { it.file.path }, attachments) }

    /** The [written] notes inside a folder, by their folder; those at the root are left out. */
    val byFolder: Map<RelativePath, List<NoteEntry>> by lazy {
        written
            .mapNotNull { note ->
                note.file.path.parent
                    ?.takeUnless { it.isRoot }
                    ?.let { it to note }
            }.groupBy({ it.first }, { it.second })
    }

    private val dailyNotes = DailyNotes()

    /** The day of the daily note at [path]; null when it is none. */
    fun dayOf(path: RelativePath): CalendarDate? = dailyNotes.dateOf(path, daily)
}
