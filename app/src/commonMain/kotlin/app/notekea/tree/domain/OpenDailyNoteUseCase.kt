package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.createMissingFolders
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.TemplateFiller
import kotlin.time.Clock

/**
 * Opens the daily note of `date`, today's where the user is when it is null, creating it when it does not exist yet: in
 * the folder and with the name of the vault's Daily notes settings, in the language and the digits its daily notes are
 * named in, its missing folders created too, starting from the settings' template filled in ([TemplateFiller]), or
 * empty when there is none or it cannot be read. A day that has its note, in whatever language it is named, gets no
 * second one; while a note may be the day's and its name cannot be read for certain, none is made
 * ([NotesError.DayUnclear]) unless a new one is wanted for that day (`newDay`): wanted before midnight, it says nothing
 * of the day after. The settings are read for it, which lists the vault, unless they were just `read`.
 */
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
            return Outcome.Success(
                FollowedLink(it, false)
            )
        }

        val unclear = settings.unclear[day].orEmpty()
        if (unclear.isNotEmpty() && newDay != day) return Outcome.Failure(NotesError.DayUnclear(day, unclear))

        val path = noteFileOperations.placeOf(vaultPath, dailyNotes.pathOf(day, settings))

        createMissingFolders(
            noteFileOperations,
            vaultPath,
            path.folder
        )?.let {
            return it
        }

        when (val created = noteFileOperations.createFile(vaultPath, path)) {
            is Outcome.Failure -> {
                return if (created.error is NotesError.NameTaken) {
                    Outcome.Success(
                        FollowedLink(path, false)
                    )
                } else {
                    created
                }
            }

            is Outcome.Success -> {}
        }

        val text = settings
            .template
            ?.let {
                noteContentStore.read(
                    vaultPath,
                    RelativePath(it + RelativePath.MARKDOWN_EXTENSION)
                )
            }?.let { template.fillAsDays(it, now.copy(day), path.nameWithoutExtension, settings) }

        if (!text.isNullOrEmpty()) {
            val written = noteContentStore.write(vaultPath, path, text)
            if (written is Outcome.Failure) return written
        }

        return Outcome.Success(
            FollowedLink(path, true)
        )
    }
}
