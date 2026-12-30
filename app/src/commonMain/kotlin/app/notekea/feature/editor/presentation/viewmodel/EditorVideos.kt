package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.FileLimits
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.attachments.YouTubeLinks
import app.notekea.feature.editor.domain.attachments.AttachmentSource
import app.notekea.feature.editor.domain.attachments.CompressStep
import app.notekea.feature.editor.domain.blocks.PieceContent
import app.notekea.feature.editor.domain.blocks.PieceText
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.presentation.attachments.AttachmentTools
import app.notekea.feature.editor.presentation.model.VideoCompression
import app.notekea.feature.editor.presentation.model.VideoToolRequest
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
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

    fun answerDownload(isWanted: Boolean) {
        host.reduce {
            it.copy(videoToolRequest = it.videoToolRequest?.takeIf { isWanted }?.copy(isAccepted = true))
        }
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

    suspend fun tooBig(sources: List<AttachmentSource>): List<AttachmentSource.File> = sources
        .filterIsInstance<AttachmentSource.File>()
        .filter { AttachmentKind.of(nameOf(it)) == AttachmentKind.VIDEO }
        .filter { tools.videoCompressor.isOverLimit(it.absolutePath, FileLimits.MAX_SYNCED_BYTES) }

    /** One drop at a time: Cancel only stops the newest FFmpeg, and the first one's tool serves the next. */
    suspend fun <T> withTool(
        note: RelativePath,
        videoCount: Int,
        work: suspend (isToolAllowed: Boolean) -> T
    ): T = compressing.withLock { work(mayUseTool(note, videoCount)) }

    suspend fun discardCopy(small: AttachmentSource, source: AttachmentSource) {
        val copy = (small as? AttachmentSource.File)?.takeIf { small != source } ?: return
        withContext(NonCancellable) { tools.videoCompressor.discard(copy.absolutePath) }
    }

    /** Nothing is downloaded before the person says so. */
    private suspend fun mayUseTool(note: RelativePath, videoCount: Int): Boolean {
        val bytes = tools.videoCompressor.toolDownloadBytes() ?: return true

        host.reduce {
            if (it.isOpen(note)) {
                it.copy(videoToolRequest = VideoToolRequest(bytes, videoCount), compressError = null)
            } else {
                it
            }
        }

        return try {
            host.state
                .map { it.videoToolRequest }
                .first { it == null || it.isAccepted } != null
        } finally {
            host.reduce { it.copy(videoToolRequest = null) }
        }
    }

    private fun nameOf(source: AttachmentSource.File): String = source
        .absolutePath
        .substringAfterLast('/')
        .substringAfterLast('\\')

    suspend fun compressed(source: AttachmentSource.File): AttachmentSource? {
        var small: AttachmentSource? = null

        host.reduce {
            it.copy(videoCompression = VideoCompression(nameOf(source)), compressError = null)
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
