package app.notekea.core.presentation.designsystem.components.tabs

import androidx.compose.runtime.Immutable

@Immutable
internal data class TabLook(
    val isSelected: Boolean,
    val isActive: Boolean,
    val isHovered: Boolean
)
