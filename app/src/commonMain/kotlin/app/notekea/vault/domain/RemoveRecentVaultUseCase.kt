package app.notekea.vault.domain

/** The folder itself is never touched. */
class RemoveRecentVaultUseCase(private val recentVaultsStore: RecentVaultsStore) {
    suspend operator fun invoke(path: String) {
        recentVaultsStore.write(
            recentVaultsStore.read().filterNot { it.path == path }
        )
    }
}
