package app.notekea.core.download.domain

/** Why a downloaded file could not be installed. */
sealed interface DownloadError {
    /** The download stopped: no connection, or the server answered with an error. */
    data object Network : DownloadError

    /** The downloaded file is not the one it should be; it was deleted. */
    data object ChecksumMismatch : DownloadError

    /** The disk is missing [neededBytes] more for the files still to download. */
    data class NotEnoughDisk(val neededBytes: Long) : DownloadError

    /** The folder could not be written. */
    data object Storage : DownloadError
}
