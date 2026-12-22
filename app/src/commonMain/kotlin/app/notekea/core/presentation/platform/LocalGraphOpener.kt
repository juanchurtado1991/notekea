package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.notes.domain.RelativePath

/** Opens the graph's tab around a note; without one, nothing offers it. */
val LocalGraphOpener = staticCompositionLocalOf<((note: RelativePath) -> Unit)?> { null }
