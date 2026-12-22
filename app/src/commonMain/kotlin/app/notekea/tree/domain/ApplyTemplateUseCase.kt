package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.templates.TemplateInsertion

/**
 * Fills the note at `note` on disk from `template`, for a note made with "New note from template":
 * the template is filled in with the note's name as its title, then inserted ([TemplateInsertion]), so an empty note
 * becomes the template and a note with text gets it at its end.
 */
class ApplyTemplateUseCase(
    private val fillTemplate: FillTemplateUseCase,
    private val noteContentStore: NoteContentStore
) {
    private val insertion = TemplateInsertion()

    suspend operator fun invoke(
        vaultPath: String,
        note: RelativePath,
        template: RelativePath,
        on: CalendarDate? = null
    ): Outcome<Unit, NotesError> {
        val filled = when (
            val outcome = fillTemplate(
                vaultPath,
                template,
                note.nameWithoutExtension,
                on
            )
        ) {
            is Outcome.Failure -> return outcome
            is Outcome.Success -> outcome.value
        }

        val text = noteContentStore.read(vaultPath, note)
            ?: return Outcome.Failure(NotesError.EntryMissing(note.value))

        val document = NoteDocument.fromText(text)
        val end = document.body.length

        val result = insertion.insert(
            document,
            end,
            end,
            filled
        )

        val body = document.body.replaceRange(
            result.edit.start,
            result.edit.end,
            result.edit.replacement
        )

        val content = document.copy(result.header, body).toText()

        return noteContentStore.replace(vaultPath, note, text, content)
    }
}
