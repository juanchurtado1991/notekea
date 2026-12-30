package app.notekea.shell.presentation.workspace

import app.notekea.feature.editor.presentation.view.NoteFooter
import app.notekea.feature.tree.presentation.model.VaultTreeState
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost

internal data class PaneContext(
    val state: VaultTreeState,
    val workspaceState: WorkspaceState,
    val viewModels: WorkspaceViewModels,
    val sidePanel: SidePanelHost,
    val footer: NoteFooter? = null
)
