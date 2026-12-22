package app.notekea.query.domain

/** Keeps the Query tab's query between runs, per vault. */
interface QueryPreferencesStore {
    suspend fun read(vaultPath: String): VaultQuery

    suspend fun write(vaultPath: String, query: VaultQuery)
}
