package app.notekea.shell.domain

import app.notekea.core.notes.domain.RelativePath

/**
 * What a chat action did to a vault's entries or bookmarks, so the window follows it as it follows the tree's own:
 * the tabs, the editors and the bookmarks heard nothing of the chat's moves (code review 2026-12-11).
 */
sealed interface ChatVaultChange {
    val vaultPath: String

    /** [from] is now [to] (a note, or a folder with everything in it); its links were rewritten in [rewritten]. */
    data class Moved(
        override val vaultPath: String,
        val from: RelativePath,
        val to: RelativePath,
        val rewritten: List<RelativePath> = emptyList(),
        val originals: Map<RelativePath, String> = emptyMap()
    ) : ChatVaultChange

    /** [path] went to the trash. */
    data class Trashed(
        override val vaultPath: String,
        val path: RelativePath
    ) : ChatVaultChange

    /** The saved bookmarks changed: a list shown is read again. */
    data class BookmarksChanged(override val vaultPath: String) : ChatVaultChange
}
