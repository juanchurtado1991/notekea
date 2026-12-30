package app.notekea.feature.vault.domain.recent

import app.notekea.feature.vault.domain.OpenVaultUseCase
import app.notekea.feature.vault.domain.Vault

/** Returns null rather than an error when the last vault cannot be opened. */
class RestoreLastVaultUseCase(
    private val recentVaultsStore: RecentVaultsStore,
    private val openVault: OpenVaultUseCase
) {
    suspend operator fun invoke(): Vault? {
        val lastVault = recentVaultsStore.read().firstOrNull() ?: return null
        return openVault(lastVault.path).valueOrNull()
    }
}
