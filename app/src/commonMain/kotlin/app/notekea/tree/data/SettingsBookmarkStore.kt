package app.notekea.tree.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.data.VaultKeyHash
import app.notekea.core.notes.data.getLines
import app.notekea.core.notes.data.putLinesOrRemove
import app.notekea.core.notes.domain.RelativePath
import app.notekea.tree.domain.BookmarkStore
import app.notekea.tree.domain.Bookmarks
import com.russhwolf.settings.Settings
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * One key per vault (`bookmarks.<hash>`, [VaultKeyHash]), the paths one per line in order; no bookmarks removes the
 * key.
 */
class SettingsBookmarkStore(
    private val settings: Settings,
    private val dispatchers: AppDispatchers
) : BookmarkStore {
    private val updating = Mutex()

    override suspend fun read(vaultPath: String): Bookmarks = withContext(
        dispatchers.io
    ) {
        saved(vaultPath)
    }

    override suspend fun update(
        vaultPath: String,
        transform: (Bookmarks) -> Bookmarks
    ): Bookmarks = updating.withLock {
        withContext(dispatchers.io) {
            val stored = saved(vaultPath)
            val changed = transform(stored)

            if (changed != stored) {
                settings.putLinesOrRemove(
                    keyOf(vaultPath),
                    changed.paths.map { it.value }
                )
            }

            changed
        }
    }

    private fun saved(vaultPath: String): Bookmarks {
        val paths = settings
            .getLines(key = keyOf(vaultPath))
            .map { RelativePath(it) }

        return Bookmarks(paths.distinct())
    }

    private fun keyOf(vaultPath: String): String = VaultKeyHash.keyOf(
        KEY_PREFIX,
        vaultPath
    )

    companion object {
        private const val KEY_PREFIX = "bookmarks."
    }
}
