package app.notekea.tree.presentation.view

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.Shortcut
import app.notekea.core.presentation.designsystem.components.NotekeaLogo
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolRail
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolRailItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.label
import app.notekea.resources.Res
import app.notekea.resources.rail_charts
import app.notekea.resources.rail_kanban
import app.notekea.resources.rail_label
import app.notekea.resources.rail_settings
import app.notekea.resources.rail_side_panel
import app.notekea.resources.rail_study
import app.notekea.resources.rail_study_count
import app.notekea.resources.rail_suggestions
import app.notekea.resources.rail_suggestions_count
import app.notekea.resources.rail_tasks
import app.notekea.resources.tree_files
import app.notekea.resources.tree_search
import app.notekea.resources.tree_switch_vault
import app.notekea.resources.tree_today
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val LOGO_SIZE_DP = 24

/**
 * The vault's tool rail on the window's left edge, shown or not the sidebar: Search notes, Files and the side panel
 * (each selected while shown), under a line the views, Today first, and at the bottom Open another vault and Settings,
 * which holds About. Notekea's logo tops the rail.
 */
@Composable
internal fun SidebarRail(
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    actions: SidebarRailActions,
    isSidePanelVisible: Boolean,
    modifier: Modifier = Modifier
) {
    NotekeaToolRail(
        panelItems(
            state,
            onIntent,
            actions,
            isSidePanelVisible
        ),
        toolItems = toolItems(state, onIntent, actions),
        label = stringResource(Res.string.rail_label),
        modifier = modifier,
        bottomItems = bottomItems(actions),
        header = { NotekeaLogo(size = LOGO_SIZE_DP.dp) }
    )
}

/** Search notes, Files and the side panel, with their shortcuts. */
@Composable
private fun panelItems(
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    actions: SidebarRailActions,
    isSidePanelVisible: Boolean
): List<NotekeaToolRailItem> {
    val conventions = state.platformConventions

    val shortcut = { it: Shortcut -> it.label(conventions.operatingSystem) }

    return listOf(
        NotekeaToolRailItem(
            NotekeaIcons.Find,
            stringResource(Res.string.tree_search),
            actions.onSearch,
            shortcut(conventions.quickSwitcherShortcut)
        ),
        NotekeaToolRailItem(
            NotekeaIcons.Files,
            stringResource(Res.string.tree_files),
            { onIntent(VaultTreeIntent.OnSidebarToggle) },
            shortcut(conventions.toggleSidebarShortcut),
            !state.isSidebarCollapsed
        ),
        NotekeaToolRailItem(
            NotekeaIcons.SidePanel,
            stringResource(Res.string.rail_side_panel),
            actions.onSidePanelToggle,
            shortcut(conventions.toggleSidePanelShortcut),
            isSidePanelVisible
        )
    )
}

/**
 * The views, by use: the day (Today, tasks), what is made (study cards, charts), what is looked through (the graph,
 * the Kanban board), then suggestions; study cards and suggestions say how many wait.
 */
@Composable
private fun toolItems(
    state: VaultTreeState,
    onIntent: (VaultTreeIntent) -> Unit,
    actions: SidebarRailActions
): List<NotekeaToolRailItem> {
    val conventions = state.platformConventions

    val shortcut = { it: Shortcut -> it.label(conventions.operatingSystem) }
    val due = actions.dueCards()
    val suggestions = actions.suggestionCount()

    return listOf(
        NotekeaToolRailItem(
            NotekeaIcons.Today,
            stringResource(Res.string.tree_today),
            { onIntent(VaultTreeIntent.OnTodayClick) },
            shortcut(conventions.todayShortcut)
        ),
        NotekeaToolRailItem(
            NotekeaIcons.Tasks,
            stringResource(Res.string.rail_tasks),
            actions.onTasks
        ),
        NotekeaToolRailItem(
            NotekeaIcons.Study,
            stringResource(Res.string.rail_study),
            actions.onStudy,
            count = due,
            countLabel = pluralStringResource(Res.plurals.rail_study_count, due, due)
        ),
        NotekeaToolRailItem(
            NotekeaIcons.Chart,
            stringResource(Res.string.rail_charts),
            actions.onCharts
        ),
        NotekeaToolRailItem(
            NotekeaIcons.Kanban,
            stringResource(Res.string.rail_kanban),
            actions.onQuery
        ),
        NotekeaToolRailItem(
            NotekeaIcons.Suggestions,
            stringResource(Res.string.rail_suggestions),
            actions.onSuggestions,
            count = suggestions,
            countLabel = pluralStringResource(
                Res.plurals.rail_suggestions_count,
                suggestions,
                suggestions
            )
        )
    )
}

/** Open another vault and Settings. */
@Composable
private fun bottomItems(actions: SidebarRailActions): List<NotekeaToolRailItem> = listOf(
    NotekeaToolRailItem(
        NotekeaIcons.SwitchVault,
        stringResource(Res.string.tree_switch_vault),
        actions.onSwitchVault
    ),
    NotekeaToolRailItem(
        NotekeaIcons.Settings,
        stringResource(Res.string.rail_settings),
        actions.onSettings
    )
)

@Preview
@Composable
private fun SidebarRailPreview() {
    NotekeaPreviewThemes {
        SidebarRail(
            TreePreviewData.state(),
            {},
            SidebarRailActions(),
            true
        )
    }
}

@Preview
@Composable
private fun SidebarRailCollapsedPreview() {
    NotekeaPreviewThemes {
        SidebarRail(
            TreePreviewData.state().copy(isSidebarCollapsed = true),
            {},
            SidebarRailActions(),
            false
        )
    }
}
