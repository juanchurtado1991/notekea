package app.notekea.feature.tree.domain.bookmarks

interface BookmarkStore {
    suspend fun read(vaultPath: String): Bookmarks

    /** Saves what transform makes of the saved bookmarks, one change at a time, so concurrent changes are not lost. */
    suspend fun update(vaultPath: String, transform: (Bookmarks) -> Bookmarks): Bookmarks
}
