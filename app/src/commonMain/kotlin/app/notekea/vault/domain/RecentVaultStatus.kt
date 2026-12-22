package app.notekea.vault.domain

import app.notekea.core.domain.time.ElapsedTime

data class RecentVaultStatus(
    val vault: Vault,
    val lastOpened: ElapsedTime,
    val isMissing: Boolean
)
