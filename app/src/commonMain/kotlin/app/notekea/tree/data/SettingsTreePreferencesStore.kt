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
        context = dispatchers.io
    ) {
        val expanded = settings
            .getLines(key = expandedKey(vaultPath = vaultPath))
            .map { RelativePath(value = it) }

        val sort = TreeSort.entries.firstOrNull {
            it.name == settings.getStringOrNull(key = SORT_KEY)
        } ?: TreeSort.NAME

        TreePreferences(
            expandedFolders = expanded.toSet(),
            sort = sort,
            sidebarWidthDp = TreePreferences.clampSidebarWidth(
                widthDp = settings.getInt(
                    key = SIDEBAR_WIDTH_KEY,
                    defaultValue = TreePreferences.DEFAULT_SIDEBAR_WIDTH_DP
                )
            ),
            isSidebarCollapsed = settings.getBoolean(
                key = SIDEBAR_COLLAPSED_KEY,
                defaultValue = false
            )
        )
    }

    override suspend fun write(
        vaultPath: String,
        preferences: TreePreferences
    ) = withContext(context = dispatchers.io) {
        settings.putLinesOrRemove(
            key = expandedKey(vaultPath = vaultPath),
            lines = preferences.expandedFolders.map { it.value }.sorted()
        )

        settings.putString(key = SORT_KEY, value = preferences.sort.name)

        settings.putInt(key = SIDEBAR_WIDTH_KEY, value = preferences.sidebarWidthDp)

        settings.putBoolean(key = SIDEBAR_COLLAPSED_KEY, value = preferences.isSidebarCollapsed)
    }

    private fun expandedKey(vaultPath: String): String =
        VaultKeyHash.keyOf(prefix = KEY_PREFIX, vaultPath = vaultPath, suffix = EXPANDED_SUFFIX)

    companion object {
        private const val EXPANDED_SUFFIX = ".expanded"
        private const val KEY_PREFIX = "tree."
        private const val SIDEBAR_COLLAPSED_KEY = "tree.sidebar.collapsed"
        private const val SIDEBAR_WIDTH_KEY = "tree.sidebar.width"
        private const val SORT_KEY = "tree.sort"
    }
}
