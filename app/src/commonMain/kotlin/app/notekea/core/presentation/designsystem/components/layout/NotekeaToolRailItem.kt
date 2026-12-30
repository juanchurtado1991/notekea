package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
data class NotekeaToolRailItem(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val shortcutHint: String? = null,
    val isSelected: Boolean = false,
    val count: Int = 0,
    val countLabel: String? = null
)
