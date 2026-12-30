package app.notekea.query.domain

interface QueryPreferencesStore {
    suspend fun read(vaultPath: String): VaultQuery

    suspend fun write(vaultPath: String, query: VaultQuery)
}
