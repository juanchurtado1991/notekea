package app.notekea.core.download.domain

sealed interface DownloadError {
    data object Network : DownloadError

    data object ChecksumMismatch : DownloadError

    data class NotEnoughDisk(val neededBytes: Long) : DownloadError

    data object Storage : DownloadError
}
