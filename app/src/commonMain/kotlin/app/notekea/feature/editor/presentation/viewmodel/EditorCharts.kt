package app.notekea.feature.editor.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.ChartFile
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.notes.domain.charts.ChartName
import app.notekea.feature.editor.domain.attachments.AttachmentSource
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.presentation.attachments.EditorAttachments
import app.notekea.feature.editor.presentation.model.ChartPick
import app.notekea.feature.editor.presentation.model.EditorIntent
import kotlinx.coroutines.Job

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

        val empty = AttachmentSource.Content(fileName, ChartFile.EMPTY.encodeToByteArray())

        // Enter followed by Create would otherwise attach two charts.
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
