package app.notekea.feature.vault.domain.recent

class RemoveRecentVaultUseCase(private val recentVaultsStore: RecentVaultsStore) {
    suspend operator fun invoke(path: String) {
        recentVaultsStore.write(recentVaultsStore.read().filterNot { it.path == path })
    }
}
