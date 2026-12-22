package app.notekea.core.presentation.designsystem.images

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * This picture at the smallest size that still covers [width] by [height] with its proportions, to save memory; it is
 * never enlarged.
 */
fun ImageBitmap.scaledToCover(width: Int, height: Int): ImageBitmap {
    val scale = max(width.toFloat() / this.width, height.toFloat() / this.height)
    if (scale >= 1f) return this

    val size = IntSize(
        (this.width * scale).roundToInt().coerceAtLeast(1),
        (this.height * scale).roundToInt().coerceAtLeast(1)
    )

    val scaled = ImageBitmap(size.width, size.height)

    Canvas(image = scaled).drawImageRect(
        this,
        IntOffset.Zero,
        IntSize(this.width, this.height),
        IntOffset.Zero,
        size,
        Paint().apply { filterQuality = FilterQuality.High }
    )

    return scaled
}
