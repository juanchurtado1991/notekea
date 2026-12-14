package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.notes.domain.RelativePath

/**
 * Opens the graph's tab around a note (its "Open graph" in the tree's and the tabs' menus). The window gives it;
 * where there is none, nothing offers it.
 */
val LocalGraphOpener = staticCompositionLocalOf<((note: RelativePath) -> Unit)?> { null }
