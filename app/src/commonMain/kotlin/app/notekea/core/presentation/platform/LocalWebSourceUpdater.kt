package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.notes.domain.RelativePath

/** Updates the web sources under a path from their pages; without one, the menu has no such item. */
val LocalWebSourceUpdater = staticCompositionLocalOf<((RelativePath) -> Unit)?> { null }
