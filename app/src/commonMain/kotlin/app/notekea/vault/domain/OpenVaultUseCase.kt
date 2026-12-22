package app.notekea.vault.domain

import app.notekea.core.domain.Outcome
import kotlin.time.Clock

/**
 * Opens the folder at a path as a vault: checks it can be read and moves it to the top of the
 * recent vaults, keeping at most [MAX_RECENT_VAULTS] so the list stays short enough to scan at a glance.
 */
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

        val opened = RecentVault(
            path,
            clock.now()
        )

        recentVaultsStore.write(
            (listOf(opened) + others).take(MAX_RECENT_VAULTS)
        )
    }

    companion object {
        const val MAX_RECENT_VAULTS = 10
    }
}
