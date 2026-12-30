package app.notekea.shell.domain

import app.notekea.core.notes.domain.RelativePath

sealed interface ChatVaultChange {
    val vaultPath: String

    data class Moved(
        override val vaultPath: String,
        val from: RelativePath,
        val to: RelativePath,
        val rewritten: List<RelativePath> = emptyList()
    ) : ChatVaultChange

    data class Rewritten(override val vaultPath: String, val path: RelativePath) : ChatVaultChange

    data class Trashed(override val vaultPath: String, val path: RelativePath) : ChatVaultChange

    data class BookmarksChanged(override val vaultPath: String) : ChatVaultChange
}
