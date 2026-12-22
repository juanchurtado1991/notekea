package app.notekea.tree.presentation.view

import androidx.compose.runtime.Immutable
import app.notekea.tree.domain.TreeSort

@Immutable
internal data class SidebarHeaderActions(
    val onSortChange: (TreeSort) -> Unit,
    val onExpandAll: () -> Unit,
    val onCollapseAll: () -> Unit,
    val onMinimize: () -> Unit
)
