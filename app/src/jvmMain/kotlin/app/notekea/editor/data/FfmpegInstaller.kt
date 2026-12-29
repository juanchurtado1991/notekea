package app.notekea.editor.data

import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.domain.InstallProgress
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * FFmpeg on this computer, downloaded with [archives] from Maven Central the first time a video needs it. [tool] is
 * this system's, null where there is none (then no video is compressed).
 */
internal class FfmpegInstaller(
    private val archives: ArchiveInstaller,
    private val tool: FfmpegTool?
) {
    private val installing = Mutex()

    /** The FFmpeg program, installed first when needed with its progress on [onDownload]; null when it cannot be. */
    suspend fun program(onDownload: suspend (Float) -> Unit): String? {
        val ffmpeg = tool?.archived ?: return null
        archives.installed(ffmpeg)?.let { return it.toString() }

        // A poster and a compression asking at once would both download it and unpack over each other.
        installing.withLock {
            if (archives.installed(ffmpeg) == null) {
                archives.install(ffmpeg).collect {
                    if (it is InstallProgress.Downloading) onDownload(it.fraction)
                }
            }
        }

        return archives.installed(ffmpeg)?.toString()
    }
}
