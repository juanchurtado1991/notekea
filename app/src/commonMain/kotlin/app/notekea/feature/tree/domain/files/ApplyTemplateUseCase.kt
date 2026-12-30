package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.templates.TemplateInsertion
import app.notekea.core.notes.domain.text.NoteDocument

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

        val text = when (val read = noteContentStore.readText(vaultPath, note)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }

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
