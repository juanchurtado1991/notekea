package app.notekea.editor.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.ChartFile
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.AttachmentSource
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.presentation.attachments.EditorAttachments
import app.notekea.editor.presentation.model.ChartPick
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.Job

/**
 * More › Chart: the vault's charts to pick one from, or a new one named by the person, attached beside the note's
 * files; its embed goes where the cursor was. The dialog takes the keyboard, so the selection is kept meanwhile.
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
            is EditorIntent.OnChartPick -> pick(path = intent.path)
            is EditorIntent.OnChartCreate -> create(name = intent.name)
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
                .sortedBy { it.value.lowercase() }

            host.reduce { it.copy(chartPick = ChartPick(charts = charts)) }
        }
    }

    private fun pick(path: RelativePath) {
        host.launch {
            val embed = attachments.embedOf(path = path)
            host.reduce { it.copy(chartPick = null) }
            textEdits.format(action = FormatAction.Embed(markdown = embed))
        }
    }

    // A name the vault cannot take, or one of the charts offered, keeps the dialog open, saying why.
    private fun create(name: String) {
        val note = host.state.value.notePath ?: return
        val pick = host.state.value.chartPick ?: return
        val trimmed = name.trim()
        val fileName = trimmed + ChartFile.EXTENSION

        val refused = when {
            !validateFileName(name = trimmed) -> {
                NotesError.InvalidName
            }

            pick.charts.any { it.name.equals(fileName, ignoreCase = true) } -> {
                NotesError.NameTaken(name = trimmed)
            }

            else -> {
                null
            }
        }

        if (refused != null) {
            host.reduce { it.copy(chartPick = pick.copy(error = refused)) }
            return
        }

        val empty = AttachmentSource.Content(
            name = fileName,
            bytes = ChartFile.EMPTY.encodeToByteArray()
        )

        // Enter, then Create, would attach two charts.
        if (creating?.isActive == true) return

        creating = host.launch {
            when (val attached = attachments.attach(note = note, source = empty)) {
                is Outcome.Failure -> {
                    val refusal = attached.error
                    host.reduce { it.copy(chartPick = it.chartPick?.copy(error = refusal)) }
                }

                is Outcome.Success -> {
                    host.reduce { it.copy(chartPick = null) }
                    textEdits.format(action = FormatAction.Embed(markdown = attached.value))
                }
            }
        }
    }

    private fun dismiss() {
        host.reduce { it.copy(chartPick = null) }
        textEdits.releasePickerSelection(isCancelled = true)
    }
}
