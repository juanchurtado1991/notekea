package app.notekea.feature.ai.presentation.manager

import app.notekea.core.download.domain.DownloadError
import app.notekea.core.download.domain.InstallProgress

sealed interface ModelStatus {
    data object NotInstalled : ModelStatus

    data object Waiting : ModelStatus

    data class Installing(val progress: InstallProgress, val isPaused: Boolean) : ModelStatus

    data class Failed(val error: DownloadError) : ModelStatus

    data object Incomplete : ModelStatus

    data object Installed : ModelStatus

    data object InUse : ModelStatus
}
