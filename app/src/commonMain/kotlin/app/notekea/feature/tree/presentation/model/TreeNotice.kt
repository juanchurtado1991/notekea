package app.notekea.feature.tree.presentation.model

sealed interface TreeNotice {
    data class MovedToVaultTrash(val name: String) : TreeNotice

    /** copy is null when even the copy could not be written: the text is kept until the note opens again. */
    data class UnsavedKept(val note: String, val copy: String?) : TreeNotice

    data class LinksUpdated(val notes: List<String>, val skippedCount: Int) : TreeNotice
}
