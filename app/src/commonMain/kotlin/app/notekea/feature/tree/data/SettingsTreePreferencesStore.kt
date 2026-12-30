package app.notekea.feature.tree.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.core.notes.data.getLines
import app.notekea.core.notes.data.putLinesOrRemove
import app.notekea.feature.tree.domain.tree.TreePreferences
import app.notekea.feature.tree.domain.tree.TreePreferencesStore
import app.notekea.feature.tree.domain.tree.TreeSort
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

class SettingsTreePreferencesStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : TreePreferencesStore {
    override suspend fun read(vaultPath: String): TreePreferences = withContext(dispatchers.io) {
        val expanded = settings
            .getLines(key = expandedKey(vaultPath))
            .map { RelativePath(it) }

        val sort = TreeSort.entries.firstOrNull {
            it.name == settings.getStringOrNull(SORT_KEY)
        } ?: TreeSort.NAME

        TreePreferences(
            expanded.toSet(),
            sort,
            TreePreferences.clampSidebarWidth(
                settings.getInt(SIDEBAR_WIDTH_KEY, TreePreferences.DEFAULT_SIDEBAR_WIDTH_DP)
            ),
            settings.getBoolean(SIDEBAR_COLLAPSED_KEY, false)
        )
    }

    override suspend fun write(vaultPath: String, preferences: TreePreferences) = withContext(dispatchers.io) {
        settings.putLinesOrRemove(expandedKey(vaultPath), preferences.expandedFolders.map { it.value }.sorted())

        settings.putString(SORT_KEY, preferences.sort.name)

        settings.putInt(SIDEBAR_WIDTH_KEY, preferences.sidebarWidthDp)

        settings.putBoolean(SIDEBAR_COLLAPSED_KEY, preferences.isSidebarCollapsed)
    }

    private fun expandedKey(vaultPath: String): String = VaultKeyHash.keyOf(KEY_PREFIX, vaultPath, EXPANDED_SUFFIX)

    companion object {
        private const val EXPANDED_SUFFIX = ".expanded"
        private const val KEY_PREFIX = "tree."
        private const val SIDEBAR_COLLAPSED_KEY = "tree.sidebar.collapsed"
        private const val SIDEBAR_WIDTH_KEY = "tree.sidebar.width"
        private const val SORT_KEY = "tree.sort"
    }
}
