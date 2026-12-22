package app.notekea.sync.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.sync.domain.SyncSettings
import app.notekea.sync.domain.SyncSettingsStore
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

/** [SyncSettingsStore] on Multiplatform Settings: three keys per vault; the token is never here (`TokenStore`). */
class SettingsSyncSettingsStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : SyncSettingsStore {
    override suspend fun read(vaultPath: String): SyncSettings? = withContext(dispatchers.io) {
        val key = keyOf(vaultPath)
        val url = settings.getStringOrNull(key + URL) ?: return@withContext null

        SyncSettings(
            url,
            settings.getBoolean(
                key + AUTO,
                true
            ),
            settings.getInt(
                key + INTERVAL,
                SyncSettings.DEFAULT_INTERVAL_MINUTES
            )
        )
    }

    override suspend fun write(
        vaultPath: String,
        settings: SyncSettings?
    ) = withContext(dispatchers.io) {
        val key = keyOf(vaultPath)

        if (settings == null) {
            listOf(URL, AUTO, INTERVAL).forEach {
                this@SettingsSyncSettingsStore.settings.remove(key + it)
            }

            return@withContext
        }

        this@SettingsSyncSettingsStore.settings.putString(
            key + URL,
            settings.remoteUrl
        )

        this@SettingsSyncSettingsStore.settings.putBoolean(
            key + AUTO,
            settings.isAuto
        )

        this@SettingsSyncSettingsStore.settings.putInt(
            key + INTERVAL,
            settings.intervalMinutes
        )
    }

    private fun keyOf(vaultPath: String): String = VaultKeyHash.keyOf(
        KEY_PREFIX,
        vaultPath
    )

    private companion object {
        const val KEY_PREFIX = "sync."
        const val URL = ".url"
        const val AUTO = ".auto"
        const val INTERVAL = ".interval"
    }
}
