package app.notekea.core.designsystem.components.tabs

import androidx.compose.runtime.Immutable

@Immutable
internal data class StripLook(
    val selectedIndex: Int,
    val isActive: Boolean,
    val closeLabel: String
)
