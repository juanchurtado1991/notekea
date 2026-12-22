package app.notekea.shell.presentation.workspace

import app.notekea.core.presentation.platform.WindowDialog
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.sidepanel.SidePanelHost
import app.notekea.tree.presentation.view.SidebarRailActions

/** The rail's actions: search, the tools, the side panel, another vault, and About or Settings, with [onDialog]. */
internal fun railActionsOf(
    viewModels: WorkspaceViewModels,
    sidePanel: SidePanelHost,
    onSearch: () -> Unit,
    onSwitchVault: () -> Unit,
    onDialog: (WindowDialog) -> Unit,
    suggestionCount: () -> Int,
    dueCards: () -> Int
) = SidebarRailActions(
    onSearch,
    {
        viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.QUERY))
    },
    {
        viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.TASKS))
    },
    {
        viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.STUDY))
    },
    {
        viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.CHARTS))
    },
    {
        viewModels.workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.SUGGESTIONS))
    },
    suggestionCount,
    dueCards,
    { sidePanel.onIntent(WorkspaceIntent.OnSidePanelToggle) },
    onSwitchVault,
    { onDialog(WindowDialog.SETTINGS) }
)
