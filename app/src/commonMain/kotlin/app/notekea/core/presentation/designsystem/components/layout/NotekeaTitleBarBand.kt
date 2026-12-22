package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.LocalTitleBarSpace

/**
 * The strip under the system title bar when content runs under it (macOS): it holds the window buttons and drags the
 * window. Empty where the system draws its own title bar.
 */
@Composable
fun NotekeaTitleBarBand(modifier: Modifier = Modifier) {
    val titleBar = LocalTitleBarSpace.current ?: return
    titleBar.dragArea(modifier.height(titleBar.height))
}

@Preview
@Composable
private fun NotekeaTitleBarBandPreview() {
    NotekeaPreviewThemes { NotekeaTitleBarBand() }
}
