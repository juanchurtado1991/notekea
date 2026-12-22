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
import co.touchlab.kermit.Logger

private const val LOG_TAG = "ChatShownSteps"
private const val UNKNOWN_PANEL_MESSAGE = "The chat named a panel the window does not have"

/**
 * Does in the window what a chat step only shows, as the person would: open a note or today's, search, show a panel or
 * a tool, split, close the other tabs, or show the note as written.
 */
internal fun showStep(step: ActionStep, viewModels: WorkspaceViewModels) {
    val editors = viewModels.editors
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
            showPanel(editors, viewModels.tree::onIntent, { openGraph(viewModels) }, step.panel)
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

/** Shows the panel the chat [named]; a name of none is logged, as nothing shows for it. */
internal fun showPanel(
    editors: PaneEditors,
    onTree: (VaultTreeIntent) -> Unit,
    onGraph: () -> Unit,
    named: String?
) {
    val workspace = editors.workspace

    when (ShownPanel.named(named)) {
        ShownPanel.FILES, ShownPanel.BOOKMARKS -> onTree(VaultTreeIntent.OnSidebarShow)
        ShownPanel.OUTLINE -> workspace.onIntent(WorkspaceIntent.OnOutlineFocusRequest)
        ShownPanel.CHAT -> workspace.onIntent(WorkspaceIntent.OnChatFocusRequest)
        ShownPanel.GRAPH -> onGraph()
        ShownPanel.TASKS -> workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.TASKS))
        ShownPanel.QUERY -> workspace.onIntent(WorkspaceIntent.OnOpen(Workspace.QUERY))
        ShownPanel.RELATED, ShownPanel.BACKLINKS -> editors.revealActiveFoot()
        null -> Logger.withTag(LOG_TAG).w { UNKNOWN_PANEL_MESSAGE }
    }
}
