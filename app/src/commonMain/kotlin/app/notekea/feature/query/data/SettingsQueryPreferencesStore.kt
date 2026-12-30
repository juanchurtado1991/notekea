package app.notekea.feature.query.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.feature.query.domain.VaultQuery
import app.notekea.feature.query.domain.describe.QueryParse
import app.notekea.feature.query.domain.save.QueryPreferencesStore
import app.notekea.feature.query.domain.save.QueryYaml
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

class SettingsQueryPreferencesStore(
    private val settings: Settings,
    private val queryYaml: QueryYaml,
    private val dispatchers: AppDispatchers
) : QueryPreferencesStore {
    override suspend fun read(vaultPath: String): VaultQuery = withContext(dispatchers.io) {
        val text = settings.getStringOrNull(keyOf(vaultPath)).orEmpty()
        (queryYaml.read(text = text) as? QueryParse.Valid)?.query ?: VaultQuery()
    }

    override suspend fun write(vaultPath: String, query: VaultQuery) = withContext(dispatchers.io) {
        settings.putString(keyOf(vaultPath), queryYaml.write(query))
    }

    private fun keyOf(vaultPath: String): String = VaultKeyHash.keyOf(KEY_PREFIX, vaultPath)

    private companion object {
        const val KEY_PREFIX = "query."
    }
}
