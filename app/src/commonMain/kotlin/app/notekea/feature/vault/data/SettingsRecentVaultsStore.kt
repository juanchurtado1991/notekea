package app.notekea.feature.vault.data

import app.notekea.core.common.AppDispatchers
import app.notekea.feature.vault.domain.recent.RecentVault
import app.notekea.feature.vault.domain.recent.RecentVaultsStore
import com.russhwolf.settings.Settings
import kotlin.time.Instant
import kotlinx.coroutines.withContext

class SettingsRecentVaultsStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : RecentVaultsStore {
    override suspend fun read(): List<RecentVault> = withContext(dispatchers.io) {
        (
            0 until settings.getInt(COUNT_KEY, 0)
        ).mapNotNull { readEntry(it) }
    }

    override suspend fun write(recentVaults: List<RecentVault>) = withContext(dispatchers.io) {
        val previousCount = settings.getInt(COUNT_KEY, 0)

        (recentVaults.size until previousCount).forEach { removeEntry(it) }

        recentVaults.forEachIndexed { index, recentVault ->
            writeEntry(index, recentVault)
        }

        settings.putInt(COUNT_KEY, recentVaults.size)
    }

    private fun openedAtKey(index: Int): String = KEY_PREFIX + index + OPENED_AT_SUFFIX

    private fun pathKey(index: Int): String = KEY_PREFIX + index + PATH_SUFFIX

    private fun readEntry(index: Int): RecentVault? {
        val path = settings.getStringOrNull(pathKey(index)) ?: return null
        val openedAtMillis = settings.getLongOrNull(openedAtKey(index)) ?: 0L

        return RecentVault(path, Instant.fromEpochMilliseconds(openedAtMillis))
    }

    private fun removeEntry(index: Int) {
        settings.remove(pathKey(index))
        settings.remove(openedAtKey(index))
    }

    private fun writeEntry(index: Int, recentVault: RecentVault) {
        settings.putString(pathKey(index), recentVault.path)

        settings.putLong(openedAtKey(index), recentVault.lastOpenedAt.toEpochMilliseconds())
    }

    companion object {
        private const val COUNT_KEY = "vaults.recent.count"
        private const val KEY_PREFIX = "vaults.recent."
        private const val OPENED_AT_SUFFIX = ".openedAt"
        private const val PATH_SUFFIX = ".path"
    }
}
