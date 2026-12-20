package app.notekea.graph.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.core.notes.data.getLines
import app.notekea.core.notes.data.putLinesOrRemove
import app.notekea.graph.domain.GraphPreferences
import app.notekea.graph.domain.GraphPreferencesStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

/** [GraphPreferencesStore] on Multiplatform Settings: one key per vault, the folders left out, one per line. */
class SettingsGraphPreferencesStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : GraphPreferencesStore {
    override suspend fun read(vaultPath: String): GraphPreferences = withContext(
        context = dispatchers.io
    ) {
        val folders = settings.getLines(key = keyOf(vaultPath = vaultPath))
        GraphPreferences(excludedFolders = folders.toSet())
    }

    override suspend fun write(
        vaultPath: String,
        preferences: GraphPreferences
    ) = withContext(context = dispatchers.io) {
        settings.putLinesOrRemove(
            key = keyOf(vaultPath = vaultPath),
            lines = preferences.excludedFolders.toList()
        )
    }

    private fun keyOf(vaultPath: String): String = VaultKeyHash.keyOf(
        prefix = KEY_PREFIX,
        vaultPath = vaultPath
    )

    private companion object {
        const val KEY_PREFIX = "graph."
    }
}
