package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelHost
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeState

/**
 * What the sidebar's parts share with [VaultTreeViewModel], besides the [ViewModelHost]: [updateTree], which flattens
 * the rows again, making an entry ([create]), opening one in a tab ([open]) and selecting one ([reveal]).
 */
internal interface TreeHost : ViewModelHost<VaultTreeState, VaultTreeEffect> {
    fun updateTree(transform: (VaultTreeState) -> VaultTreeState)

    /** The entry [make] creates, shown in the sidebar with its name ready to type; then [onCreated]. */
    fun create(
        isFolder: Boolean,
        onCreated: (RelativePath) -> Unit,
        make: suspend () -> Outcome<RelativePath, NotesError>
    )

    fun open(path: RelativePath?)

    fun reveal(path: RelativePath)
}
