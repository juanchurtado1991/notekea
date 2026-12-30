package app.notekea.core.presentation.designsystem.components.layout

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.notekea.core.presentation.platform.LocalTitleBarSpace

@Composable
fun NotekeaTitleBarBand(modifier: Modifier = Modifier) {
    val titleBar = LocalTitleBarSpace.current ?: return
    titleBar.dragArea(modifier.height(titleBar.height))
}
