package app.notekea.feature.vault.domain.recent

import app.notekea.core.common.time.ElapsedTime
import app.notekea.feature.vault.domain.Vault

data class RecentVaultStatus(
    val vault: Vault,
    val lastOpened: ElapsedTime,
    val isMissing: Boolean
)
