package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.files.FileLimits
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.editor.domain.AttachmentSource
import app.notekea.editor.domain.CompressStep
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.domain.PieceText
import app.notekea.editor.presentation.attachments.AttachmentTools
import app.notekea.editor.presentation.model.VideoCompression
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * The note's videos: a YouTube video written in the note gets its title and picture once ([onDescribed] then rereads
 * the embeds), and a video file over 100 MB is compressed before it is attached, with a cancellable progress above the
 * note.
 */
internal class EditorVideos(
    private val host: EditorHost,
    private val tools: AttachmentTools,
    private val textEdits: EditorTextEdits,
    private val onDescribed: () -> Unit
) {
    private var compression: Job? = null
    private val compressing = Mutex()

    fun cancelCompression() {
        compression?.cancel()
    }

    fun dismissCompressError() {
        host.reduce { it.copy(compressError = null) }
    }

    /** Puts YouTube [video] in the note as pasting its address does; without a title, it gets its own. */
    fun add(video: PieceContent.Title) {
        textEdits.format(
            FormatAction.Embed(PieceText.write(video))
        )

        describe(video)
    }

    /** Puts YouTube [video], pasted, at [place]. */
    fun add(video: PieceContent.Title, place: KeptPlace) {
        val end = textEdits.embed(PieceText.write(video), place)
        describe(video, end)
    }

    /**
     * Asks YouTube once for the title and picture of a [video] just written, and puts the title in its embed if it has
     * none, while the same note is open and the embed is unchanged. Its embed ends near [writtenAt].
     */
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

            // The picture is there now, and the text may have stayed the same.
            onDescribed()
        }
    }

    /**
     * Puts [title] in [video]'s embed nearest to [writtenAt], as the same untitled embed can already be in the note.
     */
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

    /** Where the copy of [part] in [text] that ends nearest to [end] starts, or -1 when [text] has none. */
    private fun nearestIndexOf(text: String, part: String, end: Int): Int {
        var nearest = -1
        var at = text.indexOf(part)

        while (at >= 0) {
            val distance = abs(at + part.length - end)
            val isNearer = nearest < 0 || distance < abs(nearest + part.length - end)
            if (isNearer) nearest = at

            at = text.indexOf(
                part,
                at + 1
            )
        }

        return nearest
    }

    /**
     * [source], or a compressed copy under 100 MB when it is a bigger video; null when that fails or is cancelled, and
     * nothing is attached.
     */
    suspend fun smallEnough(source: AttachmentSource): AttachmentSource? {
        if (source !is AttachmentSource.File) return source

        val name = source
            .absolutePath
            .substringAfterLast(delimiter = '/')
            .substringAfterLast('\\')

        val isVideo = AttachmentKind.of(name = name) == AttachmentKind.VIDEO

        val isOver = isVideo && tools.videoCompressor.isOverLimit(
            source.absolutePath,
            FileLimits.MAX_SYNCED_BYTES
        )

        if (!isOver) return source

        // One video at a time: two at once ran two FFmpegs, and Cancel stopped only the newest.
        return compressing.withLock { compressed(source, name) }
    }

    /**
     * Deletes [small], the compressed copy of [source], once it is attached or its attaching stopped; the original
     * stays.
     */
    suspend fun discardCopy(small: AttachmentSource, source: AttachmentSource) {
        val copy = (small as? AttachmentSource.File)?.takeIf { small != source } ?: return
        withContext(NonCancellable) { tools.videoCompressor.discard(copy.absolutePath) }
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

    // Shows how far a video's compression is; the compressed copy once it is done.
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
            it.copy(
                videoCompression = it.videoCompression?.copy(
                    isDownloading = isDownloading,
                    fraction = fraction
                )
            )
        }
    }
}
