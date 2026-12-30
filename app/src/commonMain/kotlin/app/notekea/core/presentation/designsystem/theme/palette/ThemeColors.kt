package app.notekea.core.presentation.designsystem.theme.palette

import androidx.compose.ui.graphics.Color

internal data class ThemeColors(
    val page: Color,
    val surface: Color,
    val sidebar: Color,
    val chrome: Color,
    val raised: Color,
    val ink: Color,
    val muted: Color,
    val lead: Color,
    val onLead: Color,
    val selection: Color,
    val onSelection: Color,
    val outline: Color,
    val divider: Color,
    val accent: Color,
    val onAccent: Color = onLead
)
