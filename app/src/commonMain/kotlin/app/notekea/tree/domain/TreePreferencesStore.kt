package app.notekea.tree.domain

interface TreePreferencesStore {
    suspend fun read(vaultPath: String): TreePreferences

    suspend fun write(vaultPath: String, preferences: TreePreferences)
}
