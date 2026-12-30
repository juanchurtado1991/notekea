package app.notekea.core.download.domain

import app.notekea.core.common.Outcome

sealed interface DownloadStep {
    data class Received(val bytesOnDisk: Long) : DownloadStep

    data class Finished(val outcome: Outcome<Unit, DownloadError>) : DownloadStep
}
