package app.notekea.editor.domain

import app.notekea.core.download.domain.DownloadError

sealed interface CompressError {
    data class ToolUnavailable(val reason: DownloadError?) : CompressError

    data object Failed : CompressError
}
