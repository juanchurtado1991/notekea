package app.notekea.core.download.domain

import app.notekea.core.domain.Outcome

/** One step of [FileDownloader.download]. */
sealed interface DownloadStep {
    data class Received(val bytesOnDisk: Long) : DownloadStep

    data class Finished(val outcome: Outcome<Unit, DownloadError>) : DownloadStep
}
