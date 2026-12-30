package app.notekea.feature.editor.data

import app.notekea.core.common.Outcome
import app.notekea.core.download.data.ArchiveInstaller
import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress
import app.notekea.feature.editor.domain.attachments.CompressError
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class FfmpegInstaller(private val archives: ArchiveInstaller, private val tool: FfmpegTool?) {
    private val installing = Mutex()

    fun installed(): String? = tool?.archived?.let { archives.installed(it) }?.toString()

    fun missingBytes(): Long? = tool?.takeIf { installed() == null }?.size

    suspend fun program(onDownload: suspend (Float) -> Unit): Outcome<String, CompressError> {
        val ffmpeg = tool?.archived ?: return Outcome.Failure(CompressError.ToolUnavailable(null))
        archives.installed(ffmpeg)?.let { return Outcome.Success(it.toString()) }
        var reason: DownloadError? = null

        // Two videos asking at once would both download and unpack over each other.
        installing.withLock {
            if (archives.installed(ffmpeg) == null) {
                archives.install(ffmpeg).collect {
                    if (it is InstallProgress.Downloading) onDownload(it.fraction)
                    if (it is InstallProgress.Failed) reason = it.error
                }
            }
        }

        return archives.installed(ffmpeg)?.let { Outcome.Success(it.toString()) }
            ?: Outcome.Failure(CompressError.ToolUnavailable(reason))
    }
}
