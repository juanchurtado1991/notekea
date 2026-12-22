package app.notekea.shell.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * What a chat action did to a vault's entries or bookmarks, so the window's tabs, editors and bookmarks follow it as
 * they follow the tree.
 */
sealed interface ChatVaultChange {
    val vaultPath: String

    /** [from] is now [to] (a note, or a folder with everything in it); its links were rewritten in [rewritten]. */
    data class Moved(
        override val vaultPath: String,
        val from: RelativePath,
        val to: RelativePath,
        val rewritten: List<RelativePath> = emptyList()
    ) : ChatVaultChange

    /** The text of the note at [path] was written again, or taken back. */
    data class Rewritten(
        override val vaultPath: String,
        val path: RelativePath
    ) : ChatVaultChange

    data class Trashed(
        override val vaultPath: String,
        val path: RelativePath
    ) : ChatVaultChange

    /** The saved bookmarks changed: a list shown is read again. */
    data class BookmarksChanged(override val vaultPath: String) : ChatVaultChange
}
