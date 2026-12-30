package app.notekea.feature.vault.presentation.welcome

import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.vault.domain.Vault
import app.notekea.feature.vault.domain.VaultError
import app.notekea.feature.vault.domain.recent.RecentVaultStatus

data class WelcomeState(
    val platformConventions: PlatformConventions,
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val recentVaults: List<RecentVaultStatus> = emptyList(),
    val panel: WelcomePanel? = null,
    val error: VaultError? = null,
    val hasUnexpectedError: Boolean = false,
    val openedVault: Vault? = null
)
