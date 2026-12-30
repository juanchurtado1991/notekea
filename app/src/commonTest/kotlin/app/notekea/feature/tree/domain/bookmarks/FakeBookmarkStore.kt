package app.notekea.feature.tree.domain.bookmarks

import app.notekea.core.notes.domain.Gate

class FakeBookmarkStore : BookmarkStore {
    val saved = mutableMapOf<String, Bookmarks>()
    val gate = Gate()

    override suspend fun read(vaultPath: String): Bookmarks {
        gate.pass()
        return saved[vaultPath] ?: Bookmarks()
    }

    override suspend fun update(vaultPath: String, transform: (Bookmarks) -> Bookmarks): Bookmarks {
        gate.pass()
        return transform(saved[vaultPath] ?: Bookmarks()).also { saved[vaultPath] = it }
    }
}
