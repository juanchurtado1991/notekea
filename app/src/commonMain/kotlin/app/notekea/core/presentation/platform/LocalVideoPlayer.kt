package app.notekea.core.presentation.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier

val LocalVideoPlayer = staticCompositionLocalOf<
    (
        @Composable (
            location: String,
            onCannotPlay: () -> Unit,
            modifier: Modifier
        ) -> Unit
    )?
> { null }
