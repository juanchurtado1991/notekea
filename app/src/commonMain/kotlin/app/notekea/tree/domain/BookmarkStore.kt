package app.notekea.tree.domain

/**
 * Keeps each vault's bookmarks between runs, in Notekea's own settings, never in the vault: its
 * files stay untouched and Obsidian's bookmarks are left alone.
 */
interface BookmarkStore {
    suspend fun read(vaultPath: String): Bookmarks

    /**
     * Saves the bookmarks as [transform] makes them from the saved ones, and returns them. One change at a time,
     * whoever asks, so none is made to a list another is changing.
     */
    suspend fun update(vaultPath: String, transform: (Bookmarks) -> Bookmarks): Bookmarks
}
