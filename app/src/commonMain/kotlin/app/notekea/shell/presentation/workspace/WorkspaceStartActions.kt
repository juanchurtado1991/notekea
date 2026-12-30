package app.notekea.shell.presentation.workspace

import androidx.compose.runtime.Immutable

@Immutable
data class WorkspaceStartActions(
    val onFindNote: () -> Unit = {},
    val onNewNote: () -> Unit = {},
    val onToday: () -> Unit = {},
    val onSearchNotes: () -> Unit = {},
    val onClipPage: () -> Unit = {}
)
