package app.notekea.editor.presentation.viewmodel

import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.YouTubeLinks
import app.notekea.editor.domain.AttachmentSource
import app.notekea.editor.domain.CompressStep
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.domain.PieceText
import app.notekea.editor.domain.VideoLimits
import app.notekea.editor.presentation.attachments.AttachmentTools
import app.notekea.editor.presentation.model.VideoCompression
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.abs

/**
 * The note's videos: a YouTube video written in the note gets its title and picture once ([onDescribed] then reads
 * the note's embeds again), and a video file over GitHub's 100 MB is compressed before it is attached, its progress
 * shown above the note and cancellable.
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

    /** Puts [video], of YouTube, in the note as pasting its address does: without a title, it gets its own. */
    fun add(video: PieceContent.Title) {
        textEdits.format(
            action = FormatAction.Embed(markdown = PieceText.write(content = video))
        )

        describe(video = video)
    }

    /**
     * Asks YouTube once for the title and picture of a [video] just written in the note, and puts the title in its
     * embed when it has none, as long as the same note is open and the embed is still there as written.
     */
    fun describe(video: PieceContent.Title) {
        val note = host.state.value.notePath ?: return
        val id = YouTubeLinks.idOf(url = video.address) ?: return
        val writtenAt = host.buffer.selection.min

        host.launch {
            val title = tools.youTubeDetails.fetch(id = id)
            val isDropped = title == null || !host.state.value.isOpen(path = note)
            if (isDropped) return@launch

            if (video.title.isBlank()) {
                giveTitle(video = video, title = title, writtenAt = writtenAt)
            }

            // The picture is there now, and the text may have stayed the same.
            onDescribed()
        }
    }

    /**
     * Puts [title] in [video]'s embed: the copy that ends nearest to [writtenAt], the cursor once it was written, as
     * the same untitled embed can be in the note already (one whose title never came).
     */
    private fun giveTitle(video: PieceContent.Title, title: String, writtenAt: Int) {
        val embed = PieceText.write(content = video)

        host.buffer.edit {
            val at = nearestIndexOf(text = toString(), part = embed, end = writtenAt)

            if (at >= 0) {
                replace(
                    start = at,
                    end = at + embed.length,
                    text = PieceText.write(content = video.copy(title = title))
                )
            }
        }
    }

    /** Where the copy of [part] in [text] that ends nearest to [end] starts, or -1 when [text] has none. */
    private fun nearestIndexOf(text: String, part: String, end: Int): Int {
        var nearest = -1
        var at = text.indexOf(string = part)

        while (at >= 0) {
            val distance = abs(n = at + part.length - end)
            val isNearer = nearest < 0 || distance < abs(n = nearest + part.length - end)
            if (isNearer) nearest = at

            at = text.indexOf(
                string = part,
                startIndex = at + 1
            )
        }

        return nearest
    }

    /**
     * [source], or a copy of it under GitHub's 100 MB when it is a bigger video, compressed with its progress above
     * the note; null when that fails or is cancelled, and the video is then not attached.
     */
    suspend fun smallEnough(source: AttachmentSource): AttachmentSource? {
        if (source !is AttachmentSource.File) return source

        val name = source
            .absolutePath
            .substringAfterLast(delimiter = '/')
            .substringAfterLast(delimiter = '\\')

        val isVideo = AttachmentKind.of(name = name) == AttachmentKind.VIDEO

        val isOver = isVideo && tools.videoCompressor.isOverLimit(
            source = source.absolutePath,
            maxBytes = VideoLimits.MAX_BYTES
        )

        if (!isOver) return source

        // One video at a time: two at once ran two FFmpegs, and Cancel stopped only the newest.
        return compressing.withLock { compressed(source = source, name = name) }
    }

    /** Lets go of [small], the compressed copy of [source] once it is attached; the video it came from stays. */
    suspend fun discardCopy(small: AttachmentSource, source: AttachmentSource) {
        val copy = (small as? AttachmentSource.File)?.takeIf { small != source } ?: return
        tools.videoCompressor.discard(path = copy.absolutePath)
    }

    private suspend fun compressed(source: AttachmentSource.File, name: String): AttachmentSource? {
        var small: AttachmentSource? = null

        host.reduce {
            it.copy(videoCompression = VideoCompression(name = name), compressError = null)
        }

        coroutineScope {
            compression = launch {
                tools
                    .videoCompressor
                    .compress(source = source.absolutePath, maxBytes = VideoLimits.MAX_BYTES)
                    .collect { step -> small = onCompressStep(step = step) ?: small }
            }
        }

        compression = null
        host.reduce { it.copy(videoCompression = null) }

        return small
    }

    // Shows how far a video's compression is; the compressed copy once it is done.
    private fun onCompressStep(step: CompressStep): AttachmentSource? {
        when (step) {
            is CompressStep.Downloading -> {
                showProgress(isDownloading = true, fraction = step.fraction)
            }

            is CompressStep.Compressing -> {
                showProgress(isDownloading = false, fraction = step.fraction)
            }

            is CompressStep.Failed -> {
                host.reduce { it.copy(compressError = step.error) }
            }

            is CompressStep.Done -> {
                return AttachmentSource.File(absolutePath = step.path)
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
