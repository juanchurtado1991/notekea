package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * One button of a [NotekeaToolRail]: its [icon], the [label] its tooltip says, the [shortcutHint] shown beside it, what
 * a click does, whether it [isSelected] (the panel it shows is open), and whether it [hasNews], a quiet dot on it.
 */
@Immutable
data class NotekeaToolRailItem(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val shortcutHint: String? = null,
    val isSelected: Boolean = false,
    val hasNews: Boolean = false
)
