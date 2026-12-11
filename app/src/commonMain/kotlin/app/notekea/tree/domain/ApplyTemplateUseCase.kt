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
 * Fills the note at `note` on disk from `template`, for a note made with "New note from template": filled in with
 * the note's name as its title and the `day` it is for, if any, then inserted ([TemplateInsertion]), so an empty
 * note becomes the template and a note with text gets it at its end.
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
        day: CalendarDate? = null
    ): Outcome<Unit, NotesError> {
        val filled = when (
            val outcome = fillTemplate(
                vaultPath,
                template,
                title = note.nameWithoutExtension,
                day = day
            )
        ) {
            is Outcome.Failure -> return outcome
            is Outcome.Success -> outcome.value
        }

        val text = noteContentStore.read(vaultPath = vaultPath, path = note)
            ?: return Outcome.Failure(error = NotesError.EntryMissing(path = note.value))

        val document = NoteDocument.fromText(text = text)
        val end = document.body.length

        val result = insertion.insert(
            note = document,
            selectionStart = end,
            selectionEnd = end,
            template = filled
        )

        val body = document.body.replaceRange(
            startIndex = result.edit.start,
            endIndex = result.edit.end,
            replacement = result.edit.replacement
        )

        val content = document.copy(header = result.header, body = body).toText()

        return noteContentStore.write(vaultPath = vaultPath, path = note, content = content)
    }
}
