package app.notekea.core.presentation.designsystem.images

import androidx.compose.ui.graphics.ImageBitmap
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class PictureScalingTest {
    @Test
    fun `a large picture shrinks to the smallest size that still covers the card, keeping its proportions`() {
        val photo = ImageBitmap(4_000, 3_000)

        val cover = photo.scaledToCover(400, 200)

        assertEquals(
            400 to 300,
            cover.width to cover.height
        )
    }

    @Test
    fun `a picture already small enough is kept as it is, never enlarged`() {
        val icon = ImageBitmap(120, 90)

        assertSame(
            icon,
            icon.scaledToCover(400, 300)
        )
    }
}
