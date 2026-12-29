package app.notekea.ai.presentation

import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress

/** Where one size stands, as its card or row shows it. */
sealed interface ModelStatus {
    data object NotInstalled : ModelStatus

    /** Another size is installing, so this one cannot start. */
    data object Waiting : ModelStatus

    data class Installing(
        val progress: InstallProgress,
        val isPaused: Boolean
    ) : ModelStatus

    data class Failed(val error: DownloadError) : ModelStatus

    data object Installed : ModelStatus

    data object InUse : ModelStatus
}
