package app.notekea.tree.domain

import app.notekea.core.notes.domain.RelativePath

sealed interface VaultChange {
    data class Created(val path: RelativePath, val isFolder: Boolean) : VaultChange

    data class Deleted(val path: RelativePath) : VaultChange

    data class Modified(val path: RelativePath) : VaultChange

    /** The platform dropped events; only a full rescan is reliable. */
    data object Overflow : VaultChange
}
