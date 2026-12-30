package app.notekea.feature.sync.presentation

import app.notekea.feature.sync.domain.GitHubLimits
import app.notekea.feature.sync.domain.SyncError
import app.notekea.feature.sync.domain.SyncSettings
import app.notekea.feature.sync.domain.SyncStatus

data class SyncSettingsState(
    val hasVault: Boolean = false,
    val url: String = "",
    val token: String = "",
    val hasToken: Boolean = false,
    val isTokenUnkept: Boolean = false,
    val isAuto: Boolean = true,
    val intervalMinutes: Int = SyncSettings.DEFAULT_INTERVAL_MINUTES,
    val isConnected: Boolean = false,
    val isBusy: Boolean = false,
    val status: SyncStatus = SyncStatus.NotConfigured,
    val error: SyncError? = null,
    val vaultBytes: Long? = null
) {
    val canConnect: Boolean get() = url.isNotBlank() && !isBusy

    val isTooLargeForGitHub: Boolean
        get() = GitHubLimits.isOver(url, vaultBytes)
}
