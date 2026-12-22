package app.notekea.shell.presentation.workspace

import app.notekea.editor.presentation.view.NoteFooter
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost
import app.notekea.tree.presentation.model.VaultTreeState

/**
 * What every pane's content is drawn from: the tree's and tabs' states, the view models and the active note's
 * [footer].
 */
internal data class PaneContext(
    val state: VaultTreeState,
    val workspaceState: WorkspaceState,
    val viewModels: WorkspaceViewModels,
    val sidePanel: SidePanelHost,
    val footer: NoteFooter? = null
)
