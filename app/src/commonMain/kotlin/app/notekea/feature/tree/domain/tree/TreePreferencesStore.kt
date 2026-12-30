package app.notekea.feature.tree.domain.tree

interface TreePreferencesStore {
    suspend fun read(vaultPath: String): TreePreferences

    suspend fun write(vaultPath: String, preferences: TreePreferences)
}
