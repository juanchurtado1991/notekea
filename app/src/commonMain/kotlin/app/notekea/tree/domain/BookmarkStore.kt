package app.notekea.tree.domain

/**
 * Keeps each vault's bookmarks between runs, in Notekea's own settings, never in the vault: its
 * files stay untouched and Obsidian's bookmarks are left alone.
 */
interface BookmarkStore {
    suspend fun read(vaultPath: String): Bookmarks

    suspend fun write(vaultPath: String, bookmarks: Bookmarks)
}
