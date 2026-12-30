package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalCalendar
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import kotlin.time.Clock

class FillTemplateUseCase(
    private val vaultSettingsReader: VaultSettingsReader,
    private val noteContentStore: NoteContentStore,
    private val localCalendar: LocalCalendar,
    private val clock: Clock
) {
    private val filler = TemplateFiller()

    suspend operator fun invoke(
        vaultPath: String,
        template: RelativePath,
        title: String,
        on: CalendarDate? = null
    ): Outcome<NoteDocument, NotesError> {
        val text = noteContentStore.read(vaultPath, template)
            ?: return Outcome.Failure(NotesError.EntryMissing(template.value))

        val settings = vaultSettingsReader.templatesOrDefault(vaultPath)

        val filled = filler.fillAsDays(
            text,
            localCalendar.momentOf(instant = clock.now()).let { now ->
                on?.let { now.copy(it) } ?: now
            },
            title,
            vaultSettingsReader.dailyNotesForNew(vaultPath),
            settings.dateFormat,
            settings.timeFormat
        )

        return Outcome.Success(NoteDocument.fromText(filled))
    }
}
