package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.ui.geometry.Size

/**
 * An attached image's display size: its own (one pixel per dp) or [requestedWidth], at most [maxWidth], proportions
 * kept; all values share one unit.
 */
fun attachmentImageSize(
    imageWidth: Int,
    imageHeight: Int,
    maxWidth: Float,
    requestedWidth: Float? = null
): Size {
    if (imageWidth <= 0 || imageHeight <= 0) return Size.Zero
    val width = minOf(requestedWidth ?: imageWidth.toFloat(), maxWidth)

    return Size(
        width,
        width * imageHeight / imageWidth
    )
}
