package app.notekea.feature.vault.domain.recent

interface RecentVaultsStore {
    suspend fun read(): List<RecentVault>

    suspend fun write(recentVaults: List<RecentVault>)
}
