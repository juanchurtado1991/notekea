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
import app.notekea.core.notes.domain.templates.DailyNotes
import app.notekea.core.notes.domain.templates.TemplateFiller
import kotlin.time.Clock

/**
 * Opens the daily note of `date`, today's where the user is when it is null, creating it when it does not exist yet: in
 * the folder and with the name of the vault's Daily notes settings, in the language its daily notes are named in, its
 * missing folders created too, starting from the settings' template filled in ([TemplateFiller]), or empty when there
 * is none or it cannot be read. A day that has its note in any of the vault's languages gets no second one.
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
        date: CalendarDate? = null
    ): Outcome<FollowedLink, NotesError> {
        val settings = vaultSettingsReader.dailyNotesOrDefault(vaultPath)

        val now = localCalendar.momentOf(clock.now())
        val day = date ?: now.date

        val places = dailyNotes.pathsOf(day, settings).map { noteFileOperations.placeOf(vaultPath, it) }

        places.firstOrNull { noteFileOperations.exists(vaultPath, it) }?.let {
            return Outcome.Success(
                FollowedLink(it, false)
            )
        }

        val path = places.first()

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
            }?.let {
                template.fill(
                    it,
                    now.copy(day),
                    path.nameWithoutExtension,
                    settings.format,
                    language = settings.languages.first()
                )
            }

        if (!text.isNullOrEmpty()) {
            val written = noteContentStore.write(vaultPath, path, text)
            if (written is Outcome.Failure) return written
        }

        return Outcome.Success(
            FollowedLink(path, true)
        )
    }
}
