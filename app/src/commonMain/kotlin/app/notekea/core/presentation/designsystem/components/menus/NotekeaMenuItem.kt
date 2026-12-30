package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

data class NotekeaMenuItem(
    val label: String,
    val onClick: () -> Unit,
    val icon: ImageVector? = null,
    val shortcutHint: String? = null,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
    val isChecked: Boolean? = null,
    val isCurrent: Boolean = false,
    val keepsMenuOpen: Boolean = false,
    val supportingText: String? = null,
    val submenu: (@Composable (onChosen: () -> Unit) -> Unit)? = null,
    val items: List<List<NotekeaMenuItem>>? = null,
    val isHeading: Boolean = false
)
