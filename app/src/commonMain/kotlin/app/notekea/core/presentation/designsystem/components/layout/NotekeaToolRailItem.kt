package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/** One button of a [NotekeaToolRail]; [isSelected] means its panel is open, and [count] is what waits behind it. */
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
