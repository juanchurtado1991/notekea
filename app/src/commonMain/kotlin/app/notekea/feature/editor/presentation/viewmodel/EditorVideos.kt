package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.FileLimits
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.attachments.YouTubeLinks
import app.notekea.feature.editor.domain.attachments.AttachmentSource
import app.notekea.feature.editor.domain.attachments.CompressStep
import app.notekea.feature.editor.domain.blocks.PieceContent
import app.notekea.feature.editor.domain.blocks.PieceText
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.presentation.attachments.AttachmentTools
import app.notekea.feature.editor.presentation.model.VideoCompression
import kotlin.math.abs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class EditorVideos(
    private val host: EditorHost,
    private val tools: AttachmentTools,
    private val textEdits: EditorTextEdits,
    private val onDescribed: () -> Unit
) {
    private var compression: Job? = null
    private val compressing = Mutex()
    private var downloadAnswer: CompletableDeferred<Boolean>? = null

    fun answerDownload(isWanted: Boolean) {
        downloadAnswer?.complete(isWanted)
    }

    fun cancelCompression() {
        compression?.cancel()
    }

    fun dismissCompressError() {
        host.reduce { it.copy(compressError = null) }
    }

    fun add(video: PieceContent.Title) {
        textEdits.format(FormatAction.Embed(PieceText.write(video)))

        describe(video)
    }

    fun add(video: PieceContent.Title, place: KeptPlace) {
        val end = textEdits.embed(PieceText.write(video), place)
        describe(video, end)
    }

    fun describe(video: PieceContent.Title, writtenAt: Int = host.buffer.selection.min) {
        val note = host.state.value.notePath ?: return
        val id = YouTubeLinks.idOf(video.address) ?: return

        textEdits.launchAt(TextRange(writtenAt)) { place ->
            val title = tools.youTubeDetails.fetch(id)
            val isDropped = title == null || !host.state.value.isOpen(note)
            if (isDropped) return@launchAt

            if (video.title.isBlank()) {
                giveTitle(video, title, textEdits.current(place).selection.min)
            }

            onDescribed()
        }
    }

    /** The nearest embed is chosen, as the same untitled embed can already be in the note. */
    private fun giveTitle(video: PieceContent.Title, title: String, writtenAt: Int) {
        val embed = PieceText.write(video)

        host.buffer.edit {
            val at = nearestIndexOf(toString(), embed, writtenAt)

            if (at >= 0) {
                replace(
                    at,
                    at + embed.length,
                    PieceText.write(video.copy(title))
                )
            }
        }
    }

    private fun nearestIndexOf(text: String, part: String, end: Int): Int {
        var nearest = -1
        var at = text.indexOf(part)

        while (at >= 0) {
            val distance = abs(at + part.length - end)
            val isNearer = nearest < 0 || distance < abs(nearest + part.length - end)
            if (isNearer) nearest = at

            at = text.indexOf(part, at + 1)
        }

        return nearest
    }

    suspend fun smallEnough(source: AttachmentSource): AttachmentSource? {
        if (source !is AttachmentSource.File) return source

        val name = source
            .absolutePath
            .substringAfterLast(delimiter = '/')
            .substringAfterLast('\\')

        val isVideo = AttachmentKind.of(name = name) == AttachmentKind.VIDEO

        val isOver = isVideo && tools.videoCompressor.isOverLimit(source.absolutePath, FileLimits.MAX_SYNCED_BYTES)

        if (!isOver) return source

        // One video at a time: Cancel only stops the newest FFmpeg.
        return compressing.withLock { if (mayUseTool()) compressed(source, name) else null }
    }

    suspend fun discardCopy(small: AttachmentSource, source: AttachmentSource) {
        val copy = (small as? AttachmentSource.File)?.takeIf { small != source } ?: return
        withContext(NonCancellable) { tools.videoCompressor.discard(copy.absolutePath) }
    }

    /** Nothing is downloaded before the person says so. */
    private suspend fun mayUseTool(): Boolean {
        val bytes = tools.videoCompressor.toolDownloadBytes() ?: return true
        val answer = CompletableDeferred<Boolean>().also { downloadAnswer = it }
        host.reduce { it.copy(videoToolBytes = bytes, compressError = null) }

        return try {
            answer.await()
        } finally {
            downloadAnswer = null
            host.reduce { it.copy(videoToolBytes = null) }
        }
    }

    private suspend fun compressed(source: AttachmentSource.File, name: String): AttachmentSource? {
        var small: AttachmentSource? = null

        host.reduce {
            it.copy(videoCompression = VideoCompression(name), compressError = null)
        }

        try {
            coroutineScope {
                compression = launch {
                    tools
                        .videoCompressor
                        .compress(source = source.absolutePath, maxBytes = FileLimits.MAX_SYNCED_BYTES)
                        .collect { step -> small = onCompressStep(step) ?: small }
                }
            }
        } finally {
            compression = null
            host.reduce { it.copy(videoCompression = null) }
        }

        return small
    }

    private fun onCompressStep(step: CompressStep): AttachmentSource? {
        when (step) {
            is CompressStep.Downloading -> {
                showProgress(true, step.fraction)
            }

            is CompressStep.Compressing -> {
                showProgress(false, step.fraction)
            }

            is CompressStep.Failed -> {
                host.reduce { it.copy(compressError = step.error) }
            }

            is CompressStep.Done -> {
                return AttachmentSource.File(step.path)
            }
        }

        return null
    }

    private fun showProgress(isDownloading: Boolean, fraction: Float) {
        host.reduce {
            it.copy(videoCompression = it.videoCompression?.copy(isDownloading = isDownloading, fraction = fraction))
        }
    }
}
