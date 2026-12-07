package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * One button of a [NotekeaToolRail]: its [icon], the [label] its tooltip says, the [shortcutHint] shown beside it, what
 * a click does, whether it [isSelected] (its panel is open), and the [count] waiting behind it, [countLabel] said.
 */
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
