package app.notekea.tree.presentation.view

import androidx.compose.runtime.Immutable

/** Each button does nothing unless its action is given; [dueCards] and [suggestionCount] say how many wait. */
@Immutable
data class SidebarRailActions(
    val onSearch: () -> Unit = {},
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
