package app.notekea.feature.vault.domain.recent

import app.notekea.core.common.time.DescribeElapsedTimeUseCase
import app.notekea.feature.vault.domain.FolderAccess
import app.notekea.feature.vault.domain.Vault
import app.notekea.feature.vault.domain.VaultFileSystem

class GetRecentVaultsUseCase(
    private val recentVaultsStore: RecentVaultsStore,
    private val vaultFileSystem: VaultFileSystem,
    private val describeElapsedTime: DescribeElapsedTimeUseCase
) {
    suspend operator fun invoke(): List<RecentVaultStatus> = recentVaultsStore.read().map { recent ->
        RecentVaultStatus(
            Vault.fromPath(recent.path),
            describeElapsedTime(recent.lastOpenedAt),
            vaultFileSystem.access(path = recent.path) == FolderAccess.MISSING
        )
    }
}
