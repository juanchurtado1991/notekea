package app.notekea.core.preferences.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.core.preferences.domain.WebUpdateLog
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

/** [WebUpdateLog] on Multiplatform Settings, a key for each vault's folder. */
class SettingsWebUpdateLog(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : WebUpdateLog {
    override suspend fun lastDay(vaultPath: String): Long? = withContext(dispatchers.io) {
        settings.getLongOrNull(keyOf(vaultPath))
    }

    override suspend fun mark(
        vaultPath: String,
        day: Long
    ) = withContext(dispatchers.io) {
        settings.putLong(keyOf(vaultPath), day)
    }

    // The vault's own key, as its bookmarks and tabs use: two folders never share one.
    private fun keyOf(vaultPath: String): String = VaultKeyHash.keyOf(
        KEY_PREFIX,
        vaultPath
    )

    private companion object {
        const val KEY_PREFIX = "app.web_updated."
    }
}
