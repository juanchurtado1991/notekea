package app.notekea.feature.tree.presentation.model

import app.notekea.core.common.files.RelativePath

sealed interface VaultTreeEffect {
    data class EntryRenamed(val from: RelativePath, val to: RelativePath) : VaultTreeEffect

    /** An editor holding one of notes takes the new text instead of raising a false conflict. */
    data class NotesRewritten(val notes: List<RelativePath>) : VaultTreeEffect

    data class EntryDeleted(val path: RelativePath) : VaultTreeEffect

    data class OpenEntry(val path: RelativePath, val inBackground: Boolean = false) : VaultTreeEffect

    data class ChooseTemplate(val folder: RelativePath) : VaultTreeEffect
}
