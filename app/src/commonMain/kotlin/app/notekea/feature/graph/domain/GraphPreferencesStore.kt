package app.notekea.feature.graph.domain

interface GraphPreferencesStore {
    suspend fun read(vaultPath: String): GraphPreferences

    suspend fun write(vaultPath: String, preferences: GraphPreferences)
}
