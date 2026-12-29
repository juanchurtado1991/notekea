package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.WINDOWS_NEW_LINE
import app.notekea.core.domain.markdown.MarkdownBlocks
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextEdit
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.notes.domain.isInTable
import app.notekea.editor.domain.AttachmentSource
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.FilesShownHere
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.domain.TableText
import app.notekea.editor.presentation.attachments.AttachmentTools
import app.notekea.editor.presentation.attachments.EditorAttachments
import app.notekea.editor.presentation.markdown.CellInput
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.withContext

/**
 * The files of the open note: its embeds, read once typing pauses; pasted, dropped or picked files attached at the
 * selection (big videos compressed first); opening and locating files. When another note opens during a slow step, its
 * edit is dropped.
 */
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
            EditorIntent.OnVideoCompressionCancel -> videos.cancelCompression()
            EditorIntent.OnCompressErrorDismiss -> videos.dismissCompressError()
        }
    }

    fun onChart(intent: EditorIntent.ChartPicking) = charts.onIntent(intent)

    /** Lists the vault's files again when another note opens: one may have been added outside Notekea. */
    fun forgetFiles() = attachments.forgetFiles()

    /**
     * Reads the files [body] embeds, then the pictures of its PDFs and videos, each made once; shown only if the same
     * note is still open.
     */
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

    /** Mod+V: a copied image is attached and embedded; copied text replaces the selection it was pasted on. */
    private fun paste() {
        val note = host.state.value.notePath ?: return
        if (!host.state.value.isEditable) return

        textEdits.launchAt(host.buffer.selection) { place ->
            val image = withContext(tools.dispatchers.io) { tools.clipboardReader.image() }

            if (!host.state.value.isOpen(note)) return@launchAt

            when {
                // An image the clipboard cannot give is explained, instead of pasting nothing or other text.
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

            // A YouTube video's address pasted alone becomes its card, then gets its title.
            val address = text?.trim()?.takeIf {
                YouTubeLinks.idOf(url = it) != null
            }

            if (address != null) {
                videos.add(PieceContent.Title("", address), place)
                return@launchAt
            }

            // The text being edited only has `\n` breaks, as [app.notekea.core.notes.domain.NoteDocument] says.
            text
                ?.replace(
                    WINDOWS_NEW_LINE,
                    NEW_LINE
                )?.let { insertPasted(it, place) }
        }
    }

    /** Puts [pasted] at [place]; in a table's cell, by the cell's rules as typing would. */
    private fun insertPasted(pasted: String, place: KeptPlace) {
        val now = textEdits.current(place)
        val isUntouched = now.isTextAsAsked
        val target = textEdits.outsideCard(now.selection)
        val start = target.min

        // An edit made here skips the field's own rules, so a cell's are applied here, where the field has cells.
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

    /** The system's picker takes the keyboard, so the selection is kept for a cancel to put back. */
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

    /**
     * Attaches every source to [note] and writes their embeds, one per line, at [place]; images get a width. If
     * another note opened meanwhile, the files stay attached but no embed is written.
     */
    private suspend fun attachAndEmbed(note: RelativePath, sources: List<AttachmentSource>, place: KeptPlace) {
        val embeds = mutableListOf<String>()

        for (source in sources) {
            val small = videos.smallEnough(source) ?: continue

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

        val isEmbedded = embeds.isNotEmpty() && host.state.value.isOpen(note)
        if (isEmbedded) textEdits.embed(embeds.joinToString(NEW_LINE), place)
    }

    // A document Notekea reads and a video open in a tab of their own; any other file with its app.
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

    /** The chosen file, copied into the vault when outside it, takes the missing embed's place. */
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
                        // The text the missing file is written in says where it is when the note was opened again.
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
