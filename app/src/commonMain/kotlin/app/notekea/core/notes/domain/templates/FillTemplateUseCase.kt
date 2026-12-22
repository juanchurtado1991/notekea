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
        val text = noteContentStore.read(vaultPath, template)
            ?: return Outcome.Failure(NotesError.EntryMissing(template.value))

        val settings = vaultSettingsReader.templatesOrDefault(vaultPath)

        val filled = filler.fill(
            text,
            // The day the note is for, when it is not today: a meeting note made for tomorrow is dated tomorrow.
            localCalendar.momentOf(instant = clock.now()).let { now ->
                on?.let { now.copy(it) } ?: now
            },
            title,
            settings.dateFormat,
            settings.timeFormat
        )

        return Outcome.Success(NoteDocument.fromText(filled))
    }
}
