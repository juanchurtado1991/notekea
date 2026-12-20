package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.WINDOWS_NEW_LINE
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.core.notes.domain.isTableRow
import app.notekea.editor.domain.AttachmentSource
import app.notekea.editor.domain.Embed
import app.notekea.editor.domain.FilesShownHere
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.presentation.attachments.AttachmentTools
import app.notekea.editor.presentation.attachments.EditorAttachments
import app.notekea.editor.presentation.markdown.CellInput
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

/**
 * The files of the open note: what it embeds, resolved a moment after the last change; a pasted image and dropped or
 * picked files attached and embedded where the selection was (a big video compressed first, [EditorVideos]); a file
 * opened with its app; a missing one located.
 * Reading the clipboard, the picker and copying take time: when another note opened meanwhile, the edit is dropped.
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
        vaultPath = vaultPath,
        attachmentStore = tools.attachmentStore,
        vaultSettingsReader = tools.vaultSettingsReader,
        attachFile = tools.attachFile,
        youTubeDetails = tools.youTubeDetails,
        dispatchers = tools.dispatchers,
        filePosters = tools.filePosters
    )
    private val charts = EditorCharts(
        host = host,
        attachments = attachments,
        textEdits = textEdits,
        validateFileName = tools.validateFileName
    )
    private var attachmentsJob: Job? = null

    fun onIntent(intent: EditorIntent.Attachment) {
        when (intent) {
            EditorIntent.OnPaste -> paste()
            is EditorIntent.OnFilesDrop -> drop(paths = intent.paths)
            EditorIntent.OnAttachmentPick -> pick()
            is EditorIntent.OnAttachmentOpen -> open(path = intent.path)
            is EditorIntent.OnAttachmentLocate -> locate(embed = intent.embed)
            EditorIntent.OnActionErrorDismiss -> host.reduce { it.copy(actionError = null) }
            EditorIntent.OnVideoCompressionCancel -> videos.cancelCompression()
            EditorIntent.OnCompressErrorDismiss -> videos.dismissCompressError()
        }
    }

    fun onChart(intent: EditorIntent.ChartPicking) = charts.onIntent(intent = intent)

    /** Lists the vault's files again when another note opens: one may have been added outside Notekea. */
    fun forgetFiles() = attachments.forgetFiles()

    /** The files [body] embeds, resolved and read a moment after the last change, so typing is never held up. */
    fun update(body: String) {
        val note = host.state.value.notePath ?: return
        attachmentsJob?.cancel()

        attachmentsJob = host.launch {
            delay(duration = PAUSE)

            val views = attachments.viewsOf(note = note, text = body)

            host.reduce {
                if (it.notePath == note) it.copy(attachments = views) else it
            }

            // The pictures of its PDFs and videos come after the note shows, each made once.
            if (!attachments.makePosters(views = views)) return@launch

            val pictured = attachments.viewsOf(note = note, text = body)

            host.reduce {
                if (it.notePath == note) it.copy(attachments = pictured) else it
            }
        }
    }

    /** Mod+V: a copied image is attached and embedded; copied text replaces the selection, as a paste does. */
    private fun paste() {
        val note = host.state.value.notePath ?: return
        if (!host.state.value.isEditable) return

        host.launch {
            val image =
                withContext(context = tools.dispatchers.io) { tools.clipboardReader.image() }

            if (!host.state.value.isOpen(path = note)) return@launch

            when {
                // An image the clipboard cannot give is explained, instead of pasting nothing or other text.
                image is Outcome.Failure -> {
                    host.reduce { it.copy(actionError = image.error) }
                    return@launch
                }

                image is Outcome.Success && image.value != null -> {
                    attachAndEmbed(
                        note = note,
                        sources = listOf(attachments.pastedImage(bytes = image.value))
                    )

                    return@launch
                }
            }

            val text = withContext(context = tools.dispatchers.io) { tools.clipboardReader.text() }

            if (!host.state.value.isOpen(path = note)) return@launch

            // A YouTube video's address pasted alone becomes its card, then gets its title (#141).
            val address = text?.trim()?.takeIf {
                YouTubeLinks.idOf(url = it) != null
            }

            if (address != null) {
                videos.add(video = PieceContent.Title(title = "", address = address))
                return@launch
            }

            // The text being edited only has `\n` breaks, as [app.notekea.core.notes.domain.NoteDocument] says.
            text?.replace(
                oldValue = WINDOWS_NEW_LINE,
                newValue = NEW_LINE
            )?.let { insertPasted(pasted = it) }
        }
    }

    /** Puts [pasted] in place of the selection; in a table's cell, by the cell's rules as typing would. */
    private fun insertPasted(pasted: String) {
        val target = textEdits.outsideCard(selection = host.buffer.selection)

        host.buffer.edit {
            val start = target.min

            // An edit made here skips the field's own rules, so a cell's are applied here.
            val isInRow = isTableRow(
                text = asCharSequence().toString(),
                offset = start
            )

            val kept = if (isInRow) CellInput.cellText(text = pasted) else pasted

            replace(start = start, end = target.max, text = kept)

            selection = TextRange(index = start + kept.length)
        }
    }

    private fun drop(paths: List<String>) {
        val note = host.state.value.notePath ?: return
        val hasNothingToDrop = !host.state.value.isEditable || paths.isEmpty()
        if (hasNothingToDrop) return

        host.launch {
            attachAndEmbed(
                note = note,
                sources = paths.map { AttachmentSource.File(absolutePath = it) }
            )
        }
    }

    /** Image or file: the system's picker takes the keyboard, so the selection is kept for the embed. */
    private fun pick() {
        val note = host.state.value.notePath ?: return
        if (!host.state.value.isEditable) return
        textEdits.keepSelectionForPicker()

        host.launch {
            val picked = tools.attachmentPicker.pickFile()

            if (picked == null) {
                onPickCancelled()
            } else {
                attachAndEmbed(
                    note = note,
                    sources = listOf(AttachmentSource.File(absolutePath = picked))
                )
            }
        }
    }

    /**
     * Attaches every source to [note] and writes their embeds, one per line, in place of the selection; images get a
     * width. The files stay attached if another note opened meanwhile, but no embed goes in it.
     */
    private suspend fun attachAndEmbed(note: RelativePath, sources: List<AttachmentSource>) {
        val embeds = mutableListOf<String>()

        for (source in sources) {
            val small = videos.smallEnough(source = source) ?: continue

            when (
                val attached = attachments.attach(
                    note = note,
                    source = small,
                    withDefaultWidth = true
                )
            ) {
                is Outcome.Success -> embeds += attached.value
                is Outcome.Failure -> host.reduce { it.copy(actionError = attached.error) }
            }

            videos.discardCopy(small = small, source = source)
        }

        if (!host.state.value.isOpen(path = note)) {
            textEdits.releasePickerSelection(isCancelled = false)
        } else if (embeds.isNotEmpty()) {
            textEdits.format(action = FormatAction.Embed(markdown = embeds.joinToString(NEW_LINE)))
        }
    }

    // A document Notekea reads and a video open in a tab of their own; any other file with its app.
    private fun open(path: RelativePath) {
        val isShownHere = FilesShownHere.holds(path = path)
        if (isShownHere) return host.emit(effect = EditorEffect.OpenFile(path = path))

        host.launch {
            val opened = tools.fileOpener.open(vaultPath = vaultPath, path = path)

            if (opened is Outcome.Failure) {
                host.reduce { it.copy(actionError = opened.error) }
            }
        }
    }

    /** Locate…: the chosen file, copied into the vault when it is outside it, takes the missing embed's place. */
    private fun locate(embed: Embed) {
        val note = host.state.value.notePath ?: return

        // An embed inside an embedded note is at a place of that note's text, not of this one: past its end it
        // stopped the editor, and within it another text would be replaced.
        val written = textEdits.textAt(range = embed.range) ?: return
        if (!written.startsWith(prefix = "![")) return

        host.launch {
            val picked = tools.attachmentPicker.pickFile() ?: return@launch
            val source = AttachmentSource.File(absolutePath = picked)

            when (
                val attached = attachments.attach(
                    note = note,
                    source = source,
                    width = embed.width
                )
            ) {
                is Outcome.Failure -> {
                    host.reduce { it.copy(actionError = attached.error) }
                }

                is Outcome.Success -> {
                    if (host.state.value.isOpen(path = note)) {
                        textEdits.replaceIfStill(
                            range = embed.range,
                            written = written,
                            replacement = attached.value
                        )
                    }
                }
            }
        }
    }

    companion object {
        private val PAUSE = 150.milliseconds
    }
}
