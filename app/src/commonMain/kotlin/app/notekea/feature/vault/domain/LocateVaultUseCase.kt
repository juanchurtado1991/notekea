package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome
import app.notekea.feature.vault.domain.recent.RemoveRecentVaultUseCase

class LocateVaultUseCase(
    private val openVault: OpenVaultUseCase,
    private val removeRecentVault: RemoveRecentVaultUseCase
) {
    suspend operator fun invoke(missingPath: String, newPath: String): Outcome<Vault, VaultError> {
        val opened = openVault(newPath)

        if (opened is Outcome.Success && newPath != missingPath) {
            removeRecentVault(missingPath)
        }

        return opened
    }
}
