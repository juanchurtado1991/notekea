package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * An attached image at its own size or [width], never wider than its space, proportions kept; [contentDescription] is
 * its alt text.
 */
@Composable
fun NotekeaAttachmentImage(
    bitmap: ImageBitmap,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    width: Dp? = null
) {
    BoxWithConstraints(modifier) {
        val size = attachmentImageSize(
            bitmap.width,
            bitmap.height,
            maxWidth.value,
            width?.value
        )

        Image(
            bitmap,
            contentDescription,
            Modifier
                .size(
                    width = size.width.dp,
                    height = size.height.dp
                ).clip(MaterialTheme.shapes.small),
            contentScale = ContentScale.Fit
        )
    }
}
