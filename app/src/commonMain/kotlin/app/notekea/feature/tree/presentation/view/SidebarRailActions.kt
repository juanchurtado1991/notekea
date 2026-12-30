package app.notekea.feature.tree.presentation.view

import androidx.compose.runtime.Immutable

@Immutable
data class SidebarRailActions(
    val onSearch: () -> Unit = {},
    val onQuery: () -> Unit = {},
    val onTasks: () -> Unit = {},
    val onMeetings: () -> Unit = {},
    val onStudy: () -> Unit = {},
    val onCharts: () -> Unit = {},
    val onSuggestions: () -> Unit = {},
    val suggestionCount: () -> Int = { 0 },
    val dueCards: () -> Int = { 0 },
    val onSidePanelToggle: () -> Unit = {},
    val onSwitchVault: () -> Unit = {},
    val onSettings: () -> Unit = {}
)
