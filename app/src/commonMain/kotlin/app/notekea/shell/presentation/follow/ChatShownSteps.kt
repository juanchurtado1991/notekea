package app.notekea.shell.presentation.follow

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.search.presentation.switcher.QuickSwitcherIntent
import app.notekea.search.presentation.switcher.QuickSwitcherMode
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.tabs.openGraph
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModels
import app.notekea.tree.presentation.model.VaultTreeIntent

/**
 * Does in the window what a chat step only shows (3.9), as the person would with the rail, the tabs and the side panel:
 * open a note or today's, search, show a panel or a tool, split, close the other tabs, or the note as written.
 */
internal fun showStep(step: ActionStep, viewModels: WorkspaceViewModels, editors: PaneEditors) {
    val workspace = viewModels.workspace

    when (step.kind) {
        ActionKind.OPEN_NOTE -> {
            step
                .notes
                .firstOrNull()
                ?.let { workspace.onIntent(WorkspaceIntent.OnOpen(it)) }
        }

        ActionKind.OPEN_TODAY -> {
            viewModels.tree.onIntent(VaultTreeIntent.OnTodayClick)
        }

        ActionKind.SEARCH -> {
            viewModels.onSwitcher(
                QuickSwitcherIntent.OnOpen(
                    QuickSwitcherMode.CONTENT,
                    step.text.orEmpty()
                )
            )
        }

        ActionKind.SHOW_PANEL -> {
            showPanel(
                step.panel.orEmpty().lowercase(),
                viewModels,
                editors
            )
        }

        ActionKind.SPLIT_PANE -> {
            workspace.onIntent(WorkspaceIntent.OnSplitRight)
        }

        ActionKind.CLOSE_OTHER_TABS -> {
            val tabs = workspace.state.value.workspace
            val pane = tabs.activePane

            val tab = tabs
                .panes
                .getOrNull(pane)
                ?.active
                ?.takeIf { it >= 0 } ?: return

            workspace.onIntent(
                WorkspaceIntent.OnCloseOthers(pane, tab)
            )
        }

        ActionKind.TOGGLE_SOURCE -> {
            editors.active.onIntent(EditorIntent.OnSourceModeToggle)
        }

        else -> {}
    }
}

private fun showPanel(panel: String, viewModels: WorkspaceViewModels, editors: PaneEditors) {
    val workspace = viewModels.workspace

    when (panel) {
        "files", "bookmarks" -> {
            viewModels.tree.onIntent(VaultTreeIntent.OnSidebarToggle)
        }

        "outline" -> {
            workspace.onIntent(WorkspaceIntent.OnOutlineFocusRequest)
        }

        "chat" -> {
            workspace.onIntent(WorkspaceIntent.OnChatFocusRequest)
        }

        "graph" -> {
            openGraph(viewModels)
        }

        "tasks" -> {
            workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.TASKS))
        }

        "query" -> {
            workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.QUERY))
        }

        "related", "backlinks" -> {
            editors.revealActiveFoot()
        }

        else -> {}
    }
}
