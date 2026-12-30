package app.notekea.vault.domain

class RemoveRecentVaultUseCase(private val recentVaultsStore: RecentVaultsStore) {
    suspend operator fun invoke(path: String) {
        recentVaultsStore.write(recentVaultsStore.read().filterNot { it.path == path })
    }
}
