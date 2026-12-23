package app.notekea.sync.domain

/** The settings, in memory; while [isFull], writing throws. */
class FakeSyncSettingsStore : SyncSettingsStore {
    var isFull = false
    val settings = mutableMapOf<String, SyncSettings>()

    override suspend fun read(vaultPath: String): SyncSettings? = settings[vaultPath]

    override suspend fun write(vaultPath: String, settings: SyncSettings?) {
        check(!isFull) { "The disk is full" }
        if (settings == null) this.settings -= vaultPath else this.settings[vaultPath] = settings
    }
}
