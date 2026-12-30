package app.notekea.core.notes.domain.templates

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.text.NoteDocument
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
        val text = when (val read = noteContentStore.readText(vaultPath, template)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }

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
