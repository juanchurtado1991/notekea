package app.notekea.editor.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.ChartName
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf
import app.notekea.editor.domain.AttachmentSource
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.presentation.attachments.EditorAttachments
import app.notekea.editor.presentation.model.ChartPick
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.Job

/**
 * More › Chart: pick one of the vault's charts or name a new one, attached beside the note's files; its embed goes
 * where the cursor was. The selection is kept while the dialog has the keyboard.
 */
internal class EditorCharts(
    private val host: EditorHost,
    private val attachments: EditorAttachments,
    private val textEdits: EditorTextEdits,
    private val validateFileName: ValidateFileNameUseCase
) {
    private var creating: Job? = null

    fun onIntent(intent: EditorIntent.ChartPicking) {
        when (intent) {
            EditorIntent.OnChartInsert -> ask()
            is EditorIntent.OnChartPick -> pick(intent.path)
            is EditorIntent.OnChartCreate -> create(intent.name)
            EditorIntent.OnChartPickDismiss -> dismiss()
        }
    }

    private fun ask() {
        if (!host.state.value.isEditable) return
        textEdits.keepSelectionForPicker()

        host.launch {
            val charts = attachments
                .files()
                .filter { it.isChart }
                .sortedBy { nameKeyOf(it.value) }

            host.reduce { it.copy(chartPick = ChartPick(charts)) }
        }
    }

    private fun pick(path: RelativePath) {
        val note = host.state.value.notePath ?: return

        host.launch {
            val embed = attachments.embedOf(path, note)
            host.reduce { it.copy(chartPick = null) }
            textEdits.format(FormatAction.Embed(embed))
        }
    }

    // A name the vault cannot take, or one of the charts offered, keeps the dialog open, saying why.
    private fun create(name: String) {
        val note = host.state.value.notePath ?: return
        val pick = host.state.value.chartPick ?: return
        val trimmed = name.trim()
        val fileName = trimmed + ChartFile.EXTENSION

        val refused = ChartName.refusal(
            trimmed,
            pick.charts,
            validateFileName
        )

        if (refused != null) {
            host.reduce { it.copy(chartPick = pick.copy(error = refused)) }
            return
        }

        val empty = AttachmentSource.Content(
            fileName,
            ChartFile.EMPTY.encodeToByteArray()
        )

        // Enter, then Create, would attach two charts.
        if (creating?.isActive == true) return

        creating = host.launch {
            when (val attached = attachments.attach(note, empty)) {
                is Outcome.Failure -> {
                    val refusal = attached.error
                    host.reduce { it.copy(chartPick = it.chartPick?.copy(error = refusal)) }
                }

                is Outcome.Success -> {
                    host.reduce { it.copy(chartPick = null) }
                    textEdits.format(FormatAction.Embed(attached.value))
                }
            }
        }
    }

    private fun dismiss() {
        host.reduce { it.copy(chartPick = null) }
        textEdits.releasePickerSelection(true)
    }
}
