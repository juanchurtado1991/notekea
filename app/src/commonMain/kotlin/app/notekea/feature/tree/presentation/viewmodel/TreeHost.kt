package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.ui.mvi.ViewModelHost
import app.notekea.feature.tree.presentation.model.VaultTreeEffect
import app.notekea.feature.tree.presentation.model.VaultTreeState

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
