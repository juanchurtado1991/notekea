package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createMissingFolders
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.TemplateFiller
import app.notekea.core.notes.domain.text.createFilled
import kotlin.time.Clock

/** No note is made while the template is unreadable or an existing one may be the day's (unless newDay). */
class OpenDailyNoteUseCase(
    private val vaultSettingsReader: VaultSettingsReader,
    private val noteFileOperations: NoteFileOperations,
    private val noteContentStore: NoteContentStore,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) {
    private val dailyNotes = DailyNotes()
    private val template = TemplateFiller()

    suspend operator fun invoke(
        vaultPath: String,
        date: CalendarDate? = null,
        read: DailyNoteSettings? = null,
        newDay: CalendarDate? = null
    ): Outcome<FollowedLink, NotesError> {
        val settings = read ?: vaultSettingsReader.dailyNotesForNew(vaultPath)

        val now = localCalendar.momentOf(clock.now())
        val day = date ?: now.date

        val places = dailyNotes.pathsOf(day, settings).map { noteFileOperations.placeOf(vaultPath, it) }

        places.firstOrNull { noteFileOperations.exists(vaultPath, it) }?.let {
            return Outcome.Success(FollowedLink(it, false))
        }

        val unclear = settings.unclear[day].orEmpty()
        if (unclear.isNotEmpty() && newDay != day) return Outcome.Failure(NotesError.DayUnclear(day, unclear))

        val path = noteFileOperations.placeOf(vaultPath, dailyNotes.pathOf(day, settings))

        val written = settings.template?.let {
            val file = RelativePath(it + RelativePath.MARKDOWN_EXTENSION)
            noteContentStore.readText(vaultPath, noteFileOperations.placeOf(vaultPath, file))
        }

        if (written is Outcome.Failure && written.error !is NotesError.EntryMissing) return written

        createMissingFolders(
            noteFileOperations,
            vaultPath,
            path.folder
        )?.let {
            return it
        }

        val text = written
            ?.valueOrNull()
            ?.let { template.fillAsDays(it, now.copy(day), path.nameWithoutExtension, settings) }
            .orEmpty()

        val made = createFilled(noteFileOperations, noteContentStore, vaultPath, path, text)
        val isThere = made.errorOrNull() is NotesError.NameTaken
        if (made is Outcome.Failure && !isThere) return made
        return Outcome.Success(FollowedLink(path, !isThere))
    }
}
