package app.notekea.feature.vault.domain

import app.notekea.core.common.Outcome
import app.notekea.feature.vault.domain.recent.RecentVault
import app.notekea.feature.vault.domain.recent.RecentVaultsStore
import kotlin.time.Clock

class OpenVaultUseCase(
    private val vaultFileSystem: VaultFileSystem,
    private val recentVaultsStore: RecentVaultsStore,
    private val clock: Clock
) {
    suspend operator fun invoke(path: String): Outcome<Vault, VaultError> = when (
        vaultFileSystem.access(path)
    ) {
        FolderAccess.AVAILABLE -> {
            rememberAsMostRecent(path)
            Outcome.Success(Vault.fromPath(path))
        }

        FolderAccess.MISSING -> {
            Outcome.Failure(VaultError.FolderMissing(path))
        }

        FolderAccess.NOT_READABLE -> {
            Outcome.Failure(VaultError.PermissionDenied(path))
        }
    }

    private suspend fun rememberAsMostRecent(path: String) {
        val others = recentVaultsStore.read().filterNot { it.path == path }

        val opened = RecentVault(path, clock.now())

        recentVaultsStore.write((listOf(opened) + others).take(MAX_RECENT_VAULTS))
    }

    companion object {
        const val MAX_RECENT_VAULTS = 10
    }
}
