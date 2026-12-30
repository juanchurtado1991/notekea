package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.ui.geometry.Size

fun attachmentImageSize(
    imageWidth: Int,
    imageHeight: Int,
    maxWidth: Float,
    requestedWidth: Float? = null
): Size {
    if (imageWidth <= 0 || imageHeight <= 0) return Size.Zero
    val width = minOf(requestedWidth ?: imageWidth.toFloat(), maxWidth)

    return Size(width, width * imageHeight / imageWidth)
}
