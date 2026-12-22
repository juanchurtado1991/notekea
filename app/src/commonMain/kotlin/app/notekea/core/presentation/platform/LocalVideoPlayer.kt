package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

/**
 * Plays the video file at an absolute path with its controls, calling `onCannotPlay` when the system cannot play it;
 * without one, a video opens in its app.
 */
val LocalVideoPlayer = staticCompositionLocalOf<
    (
        @Composable (
            location: String,
            onCannotPlay: () -> Unit,
            modifier: Modifier
        ) -> Unit
    )?
> { null }
