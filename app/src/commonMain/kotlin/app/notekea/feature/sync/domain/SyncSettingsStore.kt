package app.notekea.feature.sync.domain

interface SyncSettingsStore {
    suspend fun read(vaultPath: String): SyncSettings?

    suspend fun write(vaultPath: String, settings: SyncSettings?)
}
