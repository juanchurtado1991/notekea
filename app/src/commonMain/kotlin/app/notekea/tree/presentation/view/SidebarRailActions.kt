package app.notekea.tree.presentation.view

import androidx.compose.runtime.Immutable

/**
 * What the tool rail's buttons beyond the tree do, each nothing unless given: search, the tools' tabs (suggestions
 * with a dot while [hasSuggestionNews]), the side panel, and at the bottom another vault and Settings.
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
    val hasSuggestionNews: () -> Boolean = { false },
    val onSidePanelToggle: () -> Unit = {},
    val onSwitchVault: () -> Unit = {},
    val onSettings: () -> Unit = {}
)
