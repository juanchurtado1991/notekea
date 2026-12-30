package app.notekea.core.presentation.designsystem.components.attachments

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

class ScaledBitmapPainter(private val bitmap: ImageBitmap, private val size: Size) : Painter() {
    override val intrinsicSize: Size get() = size

    override fun DrawScope.onDraw() {
        drawImage(
            bitmap,
            IntOffset.Zero,
            IntSize(bitmap.width, bitmap.height),
            dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
        )
    }

    // Equal for the same image and size, so a recomposition that rebuilds it redraws nothing.
    override fun equals(other: Any?): Boolean =
        other is ScaledBitmapPainter &&
            other.bitmap == bitmap &&
            other.size == size

    override fun hashCode(): Int = 31 * bitmap.hashCode() + size.hashCode()
}
