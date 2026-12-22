package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * One tab of a [NotekeaTabStrip]: [key] stays the same while it is open, a non-null [unsavedLabel] shows an unsaved
 * dot, and [iconTint] applies except on the active pane's selected tab.
 */
@Immutable
data class NotekeaTabStripItem(
    val key: String,
    val label: String,
    val icon: ImageVector? = null,
    val unsavedLabel: String? = null,
    val iconTint: Color? = null
)
