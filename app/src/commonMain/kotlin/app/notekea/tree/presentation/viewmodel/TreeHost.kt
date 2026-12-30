package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.ViewModelHost
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeState

internal interface TreeHost : ViewModelHost<VaultTreeState, VaultTreeEffect> {
    fun updateTree(transform: (VaultTreeState) -> VaultTreeState)

    fun create(
        isFolder: Boolean,
        onCreated: (RelativePath) -> Unit,
        make: suspend () -> Outcome<RelativePath, NotesError>
    )

    fun open(path: RelativePath?)

    fun reveal(path: RelativePath)
}
