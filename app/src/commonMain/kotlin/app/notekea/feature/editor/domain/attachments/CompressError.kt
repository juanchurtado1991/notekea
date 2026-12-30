package app.notekea.feature.editor.domain.attachments

import app.notekea.core.download.domain.DownloadError

sealed interface CompressError {
    data class ToolUnavailable(val reason: DownloadError?) : CompressError

    data object Failed : CompressError
}
