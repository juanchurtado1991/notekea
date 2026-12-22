package app.notekea.core.presentation.platform

import androidx.compose.runtime.staticCompositionLocalOf
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions

/** What dialogs follow of the system; the window provides the real ones, previews and tests get Linux's. */
val LocalPlatformConventions = staticCompositionLocalOf { PreviewPlatformConventions.linux }
