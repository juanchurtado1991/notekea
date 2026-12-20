package app.notekea.shell.presentation.workspace

import app.notekea.editor.presentation.view.EditorPaneTools
import app.notekea.editor.presentation.view.NoteFooter
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost
import app.notekea.tree.presentation.model.VaultTreeState

/**
 * What every pane's content is drawn from: the tree's and the tabs' states, the view models, each pane's tools and the
 * active note's [footer].
 */
internal data class PaneContext(
    val state: VaultTreeState,
    val workspaceState: WorkspaceState,
    val viewModels: WorkspaceViewModels,
    val panes: List<EditorPaneTools>,
    val sidePanel: SidePanelHost,
    val footer: NoteFooter? = null
)
