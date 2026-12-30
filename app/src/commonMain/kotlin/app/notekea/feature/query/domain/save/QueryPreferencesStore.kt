package app.notekea.feature.query.domain.save

import app.notekea.feature.query.domain.VaultQuery

interface QueryPreferencesStore {
    suspend fun read(vaultPath: String): VaultQuery

    suspend fun write(vaultPath: String, query: VaultQuery)
}
