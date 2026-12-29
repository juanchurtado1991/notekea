package app.notekea.editor.domain

import app.notekea.core.download.domain.DownloadError

/** Why a video could not be compressed; the video is then not attached and the note is unchanged. */
sealed interface CompressError {
    /** FFmpeg could not be downloaded, and why; no [reason] where there is none for the system. */
    data class ToolUnavailable(val reason: DownloadError?) : CompressError

    /** FFmpeg could not read the video, or could not make it small enough. */
    data object Failed : CompressError
}
