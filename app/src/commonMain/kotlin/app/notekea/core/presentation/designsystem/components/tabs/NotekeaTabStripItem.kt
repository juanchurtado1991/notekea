package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

@Immutable
data class NotekeaTabStripItem(
    val key: String,
    val label: String,
    val icon: ImageVector? = null,
    val unsavedLabel: String? = null,
    val iconTint: Color? = null
)
