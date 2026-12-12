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

/**
 * Reads the `template` note and fills it in for a note named `title`: `{{date}}` and `{{time}}` are
 * now, where the user is, in the vault's Templates formats ([TemplateSettings]); the result is split into frontmatter
 * and body. A template that cannot be read fails with [NotesError.EntryMissing].
 */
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
        val text = noteContentStore.read(vaultPath = vaultPath, path = template)
            ?: return Outcome.Failure(error = NotesError.EntryMissing(path = template.value))

        val settings =
            vaultSettingsReader.templates(vaultPath = vaultPath) ?: TemplateSettings.DEFAULT

        val filled = filler.fill(
            template = text,
            // The day the note is for, when it is not today: a meeting note made for tomorrow is dated tomorrow.
            moment = localCalendar.momentOf(instant = clock.now()).let { now ->
                on?.let { now.copy(date = it) } ?: now
            },
            title = title,
            dateFormat = settings.dateFormat,
            timeFormat = settings.timeFormat
        )

        return Outcome.Success(value = NoteDocument.fromText(text = filled))
    }
}
