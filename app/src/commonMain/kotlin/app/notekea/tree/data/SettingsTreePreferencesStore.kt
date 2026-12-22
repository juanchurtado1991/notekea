package app.notekea.tree.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.core.notes.data.getLines
import app.notekea.core.notes.data.putLinesOrRemove
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.domain.TreePreferencesStore
import app.notekea.tree.domain.TreeSort
import com.russhwolf.settings.Settings
import kotlinx.coroutines.withContext

/**
 * [TreePreferencesStore] on Multiplatform Settings. The sort and the sidebar's width and visibility are one key each
 * for all vaults; a vault's expanded folders are one key named after a hash of its path ([VaultKeyHash]), holding
 * relative paths one per line. An unknown sort falls back to sorting by name and a width out of bounds is clamped.
 */
class SettingsTreePreferencesStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : TreePreferencesStore {
    override suspend fun read(vaultPath: String): TreePreferences = withContext(
        dispatchers.io
    ) {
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
                settings.getInt(
                    SIDEBAR_WIDTH_KEY,
                    TreePreferences.DEFAULT_SIDEBAR_WIDTH_DP
                )
            ),
            settings.getBoolean(
                SIDEBAR_COLLAPSED_KEY,
                false
            )
        )
    }

    override suspend fun write(
        vaultPath: String,
        preferences: TreePreferences
    ) = withContext(dispatchers.io) {
        settings.putLinesOrRemove(
            expandedKey(vaultPath),
            preferences.expandedFolders.map { it.value }.sorted()
        )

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
