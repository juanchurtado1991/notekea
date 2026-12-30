package app.notekea.shell.presentation.workspace

import app.notekea.editor.presentation.view.NoteFooter
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost
import app.notekea.tree.presentation.model.VaultTreeState

internal data class PaneContext(
    val state: VaultTreeState,
    val workspaceState: WorkspaceState,
    val viewModels: WorkspaceViewModels,
    val sidePanel: SidePanelHost,
    val footer: NoteFooter? = null
)
