package app.notekea.core.presentation.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/** The name of an entry that is gone: as readable as any muted text, so its color is not what says it is gone. */
val ColorScheme.missingEntry: Color
    get() = onSurfaceVariant

/**
 * The sidebar's material (tool rail, tree, side panel), in the theme's second color so the note stands in front; kept
 * in [ColorScheme.surfaceDim], which no Material component here reads.
 */
val ColorScheme.sidebarSurface: Color
    get() = surfaceDim

/** The window's chrome (the row of tabs), in the theme's second color; kept in [ColorScheme.surfaceBright]. */
val ColorScheme.chromeSurface: Color
    get() = surfaceBright
