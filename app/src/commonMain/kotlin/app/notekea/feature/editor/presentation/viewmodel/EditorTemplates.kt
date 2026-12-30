package app.notekea.feature.editor.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.notes.domain.templates.TemplateInsertion
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.properties.EditorProperties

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

    suspend fun insert(template: RelativePath) {
        val state = host.state.value
        val path = state.notePath ?: return
        val document = saving.opened

        if (document == null || !state.isEditable) return textEdits.releasePickerSelection(false)

        val filled = when (
            val outcome = fillTemplate(
                vaultPath,
                template,
                path.nameWithoutExtension
            )
        ) {
            is Outcome.Failure -> {
                textEdits.releasePickerSelection(false)
                host.reduce { it.copy(actionError = outcome.error) }
                return
            }

            is Outcome.Success -> {
                outcome.value
            }
        }

        val selection = textEdits.takePickerSelection()

        val header = properties.headerWithPending(document)
        val removal = textEdits.removal(selection)

        val result = templateInsertion.insert(
            document.copy(header, removal.on(host.buffer.text.toString())),
            removal.selectionEnd,
            removal.selectionEnd,
            filled
        )

        textEdits.apply(listOf(removal, result.edit))

        if (result.header != header) properties.change(result.header)

        host.emit(EditorEffect.FocusText)
    }
}
