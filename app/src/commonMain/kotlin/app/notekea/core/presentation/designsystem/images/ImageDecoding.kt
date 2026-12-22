package app.notekea.core.presentation.designsystem.images

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * [bytes] as a picture, decoded on [dispatcher]; null when Skia cannot read them (a broken or renamed file). A picture
 * wider than [maxWidth] is kept at that width: a camera's photo would hold a hundred megabytes of memory to be
 * drawn a few hundred points wide.
 */
suspend fun decodedImage(
    bytes: ByteArray,
    dispatcher: CoroutineDispatcher,
    maxWidth: Int? = null
): ImageBitmap? = withContext(dispatcher) {
    try {
        val whole = bytes.decodeToImageBitmap()
        val isSmall = maxWidth == null || whole.width <= maxWidth

        if (isSmall) {
            whole
        } else {
            narrowed(whole, maxWidth)
        }
    } catch (_: IllegalArgumentException) {
        null
    }
}

private fun narrowed(image: ImageBitmap, width: Int): ImageBitmap {
    val height = (image.height.toLong() * width / image.width).toInt().coerceAtLeast(1)

    val narrow = ImageBitmap(width, height)

    Canvas(image = narrow).drawImageRect(
        image,
        dstSize = IntSize(width, height),
        paint = Paint().apply { filterQuality = FilterQuality.High }
    )

    return narrow
}
