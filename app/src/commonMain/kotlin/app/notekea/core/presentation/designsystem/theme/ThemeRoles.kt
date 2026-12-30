package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

val ColorScheme.missingEntry: Color
    get() = onSurfaceVariant

/** Kept in [ColorScheme.surfaceDim], which no Material component here reads. */
val ColorScheme.sidebarSurface: Color
    get() = surfaceDim

/** Kept in [ColorScheme.surfaceBright]. */
val ColorScheme.chromeSurface: Color
    get() = surfaceBright
