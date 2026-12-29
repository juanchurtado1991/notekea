package app.notekea.editor.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.templates.TemplateInsertion
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.properties.EditorProperties

/**
 * Insert template: the picker opens for the open note, and the chosen template is filled in where the selection was,
 * its properties merged into the note's frontmatter.
 */
internal class EditorTemplates(
    private val host: EditorHost,
    private val vaultPath: String,
    private val fillTemplate: FillTemplateUseCase,
    private val saving: EditorSaving,
    private val properties: EditorProperties,
    private val textEdits: EditorTextEdits
) {
    private val templateInsertion = TemplateInsertion()

    fun request() {
        textEdits.requestPicker(EditorEffect.RequestTemplate)
    }

    /**
     * Fills [template] in and inserts it at the picker's selection as one edit; its properties merge into the
     * frontmatter, saved at once. A template that cannot be read shows a banner.
     */
    suspend fun insert(template: RelativePath) {
        val state = host.state.value
        val path = state.notePath ?: return
        val document = saving.opened ?: return

        if (!state.isEditable) return

        val filled = when (
            val outcome = fillTemplate(
                vaultPath,
                template,
                path.nameWithoutExtension
            )
        ) {
            is Outcome.Failure -> {
                host.reduce { it.copy(actionError = outcome.error) }
                return
            }

            is Outcome.Success -> {
                outcome.value
            }
        }

        val selection = textEdits.takePickerSelection()

        val header = properties.headerWithPending(document)

        val result = templateInsertion.insert(
            document.copy(
                header,
                host.buffer.text.toString()
            ),
            selection.start,
            selection.end,
            filled
        )

        textEdits.apply(result.edit)

        if (result.header != header) properties.change(result.header)

        host.emit(EditorEffect.FocusText)
    }
}
