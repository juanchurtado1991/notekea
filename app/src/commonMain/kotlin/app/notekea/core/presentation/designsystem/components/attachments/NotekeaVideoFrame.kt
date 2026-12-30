package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun NotekeaVideoFrame(
    controls: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    video: @Composable () -> Unit
) {
    Column(modifier.background(MaterialTheme.colorScheme.surfaceContainer)) {
        Box(
            Modifier
                .fillMaxWidth()
                .weight(weight = 1f)
                .background(MaterialTheme.colorScheme.scrim)
        ) { video() }

        controls()
    }
}
