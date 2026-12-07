package app.notekea.tree.presentation.view

import androidx.compose.runtime.Immutable

/**
 * What the tool rail's buttons beyond the tree do, each nothing unless given: search, the tools' tabs (study and
 * suggestions with how many wait: [dueCards], [suggestionCount]), the side panel, another vault and Settings.
 */
@Immutable
data class SidebarRailActions(
    val onSearch: () -> Unit = {},
    val onGraph: () -> Unit = {},
    val onQuery: () -> Unit = {},
    val onTasks: () -> Unit = {},
    val onStudy: () -> Unit = {},
    val onCharts: () -> Unit = {},
    val onSuggestions: () -> Unit = {},
    val suggestionCount: () -> Int = { 0 },
    val dueCards: () -> Int = { 0 },
    val onSidePanelToggle: () -> Unit = {},
    val onSwitchVault: () -> Unit = {},
    val onSettings: () -> Unit = {}
)
