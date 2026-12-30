package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.Outcome
import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.common.StringPatterns.WINDOWS_NEW_LINE
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.markdown.MarkdownBlocks
import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.attachments.YouTubeLinks
import app.notekea.core.notes.domain.text.TextEdit
import app.notekea.core.notes.domain.text.isInTable
import app.notekea.feature.editor.domain.attachments.AttachmentSource
import app.notekea.feature.editor.domain.attachments.FilesShownHere
import app.notekea.feature.editor.domain.blocks.PieceContent
import app.notekea.feature.editor.domain.editing.TableText
import app.notekea.feature.editor.domain.embeds.Embed
import app.notekea.feature.editor.presentation.attachments.AttachmentTools
import app.notekea.feature.editor.presentation.attachments.EditorAttachments
import app.notekea.feature.editor.presentation.markdown.CellInput
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.EditorIntent
import kotlinx.coroutines.withContext

internal class EditorFiles(
    private val host: EditorHost,
    private val vaultPath: String,
    private val tools: AttachmentTools,
    private val textEdits: EditorTextEdits,
    private val videos: EditorVideos,
    private val onPickCancelled: () -> Unit
) {
    private val attachments = EditorAttachments(
        vaultPath,
        tools.noteScanner,
        tools.attachmentStore,
        tools.vaultSettingsReader,
        tools.attachFile,
        tools.youTubeDetails,
        tools.dispatchers,
        tools.filePosters
    )
    private val charts = EditorCharts(
        host,
        attachments,
        textEdits,
        tools.validateFileName
    )

    fun onIntent(intent: EditorIntent.Attachment) {
        when (intent) {
            EditorIntent.OnPaste -> paste()
            is EditorIntent.OnFilesDrop -> drop(intent.paths)
            EditorIntent.OnAttachmentPick -> pick()
            is EditorIntent.OnAttachmentOpen -> open(intent.path)
            is EditorIntent.OnAttachmentLocate -> locate(intent.embed)
            EditorIntent.OnActionErrorDismiss -> host.reduce { it.copy(actionError = null) }
            is EditorIntent.OnVideoToolAnswer -> videos.answerDownload(intent.isWanted)
            EditorIntent.OnVideoCompressionCancel -> videos.cancelCompression()
            EditorIntent.OnCompressErrorDismiss -> videos.dismissCompressError()
        }
    }

    fun onChart(intent: EditorIntent.ChartPicking) = charts.onIntent(intent)

    fun forgetFiles() = attachments.forgetFiles()

    suspend fun read(body: String) {
        val note = host.state.value.notePath ?: return
        val views = attachments.viewsOf(note, body)

        host.reduce {
            if (it.notePath == note) it.copy(attachments = views) else it
        }

        if (!attachments.makePosters(views)) return
        val pictured = attachments.viewsOf(note, body)

        host.reduce {
            if (it.notePath == note) it.copy(attachments = pictured) else it
        }
    }

    private fun paste() {
        val note = host.state.value.notePath ?: return
        if (!host.state.value.isEditable) return

        textEdits.launchAt(host.buffer.selection) { place ->
            val image = withContext(tools.dispatchers.io) { tools.clipboardReader.image() }

            if (!host.state.value.isOpen(note)) return@launchAt

            when {
                image is Outcome.Failure -> {
                    host.reduce { it.copy(actionError = image.error) }
                    return@launchAt
                }

                image is Outcome.Success && image.value != null -> {
                    attachAndEmbed(
                        note,
                        listOf(tools.attachFile.pastedImage(image.value)),
                        place
                    )

                    return@launchAt
                }
            }

            val text = withContext(tools.dispatchers.io) { tools.clipboardReader.text() }

            if (!host.state.value.isOpen(note)) return@launchAt

            val address = text?.trim()?.takeIf {
                YouTubeLinks.idOf(url = it) != null
            }

            if (address != null) {
                videos.add(PieceContent.Title("", address), place)
                return@launchAt
            }

            text
                ?.replace(WINDOWS_NEW_LINE, NEW_LINE)
                ?.let { insertPasted(it, place) }
        }
    }

    private fun insertPasted(pasted: String, place: KeptPlace) {
        val now = textEdits.current(place)
        val isUntouched = now.isTextAsAsked
        val target = textEdits.outsideCard(now.selection)
        val start = target.min

        // An edit made here skips the field's input rules, so the table cell's rules are applied by hand.
        val table = TableText
            .at(host.buffer.text.toString(), start)
            .takeUnless { host.state.value.isSourceMode }

        val isInCell = table != null && start <= table.end
        val kept = if (isInCell) CellInput.cellText(pasted) else pasted
        val end = start + kept.length
        val edit = TextEdit(start, target.max, kept, end, end)
        if (isUntouched) textEdits.apply(edit) else textEdits.applyAside(edit)
    }

    private fun drop(paths: List<String>) {
        val note = host.state.value.notePath ?: return
        val hasNothingToDrop = !host.state.value.isEditable || paths.isEmpty()
        if (hasNothingToDrop) return

        textEdits.launchAt(host.buffer.selection) { place ->
            attachAndEmbed(
                note,
                paths.map { AttachmentSource.File(it) },
                place
            )
        }
    }

    private fun pick() {
        val note = host.state.value.notePath ?: return
        if (!host.state.value.isEditable) return
        textEdits.keepSelectionForPicker()

        textEdits.launchAt(host.buffer.selection) { place ->
            val picked = tools.attachmentPicker.pickFile()

            if (picked == null) {
                onPickCancelled()
            } else {
                textEdits.releasePickerSelection(false)

                attachAndEmbed(
                    note,
                    listOf(AttachmentSource.File(picked)),
                    place
                )
            }
        }
    }

    private suspend fun attachAndEmbed(note: RelativePath, sources: List<AttachmentSource>, place: KeptPlace) {
        val tooBig = videos.tooBig(sources)

        val embeds = if (tooBig.isEmpty()) {
            attach(note, sources, tooBig)
        } else {
            videos.withTool(note, tooBig.size) { isToolAllowed ->
                attach(note, if (isToolAllowed) sources else sources - tooBig, tooBig)
            }
        }

        val isEmbedded = embeds.isNotEmpty() && host.state.value.isOpen(note)
        if (isEmbedded) textEdits.embed(embeds.joinToString(NEW_LINE), place)
    }

    private suspend fun attach(
        note: RelativePath,
        sources: List<AttachmentSource>,
        tooBig: List<AttachmentSource.File>
    ): List<String> {
        val embeds = mutableListOf<String>()

        for (source in sources) {
            val isTooBig = source is AttachmentSource.File && source in tooBig
            val small = if (isTooBig) videos.compressed(source) ?: continue else source
            if (small != source) attachments.forgetMissingPictures()

            try {
                when (
                    val attached = attachments.attach(
                        note,
                        small,
                        withDefaultWidth = true
                    )
                ) {
                    is Outcome.Success -> embeds += attached.value
                    is Outcome.Failure -> host.reduce { it.copy(actionError = attached.error) }
                }
            } finally {
                videos.discardCopy(small, source)
            }
        }

        return embeds
    }

    private fun open(path: RelativePath) {
        val isShownHere = FilesShownHere.holds(path)
        if (isShownHere) return host.emit(EditorEffect.OpenFile(path))

        host.launch {
            val opened = tools.fileOpener.open(vaultPath, path)

            if (opened is Outcome.Failure) {
                host.reduce { it.copy(actionError = opened.error) }
            }
        }
    }

    private fun locate(embed: Embed) {
        val note = host.state.value.notePath ?: return

        val written = textEdits.textAt(embed.range) ?: return
        if (!MarkdownBlocks.opensEmbed(written)) return

        val range = TextRange(embed.range.first, embed.range.last + 1)

        textEdits.launchAt(range) { place ->
            val picked = tools.attachmentPicker.pickFile() ?: return@launchAt
            val source = AttachmentSource.File(picked)

            when (
                val attached = attachments.attach(
                    note,
                    source,
                    embed
                )
            ) {
                is Outcome.Failure -> {
                    host.reduce { it.copy(actionError = attached.error) }
                }

                is Outcome.Success -> {
                    if (host.state.value.isOpen(note)) {
                        val now = textEdits.kept(place)?.selection ?: range
                        val isInCell = isInTable(host.buffer.text.toString(), now.min)

                        textEdits.replaceIfStill(
                            now.min until now.max,
                            written,
                            if (isInCell) MarkdownSyntax.inCell(attached.value) else attached.value
                        )
                    }
                }
            }
        }
    }
}
