package app.notekea.charts.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chart stays under its tools: a chart panned under the floating shapes and bar never paints over them. */
@OptIn(ExperimentalTestApi::class)
class ChartEditorClipTest {
    @Test
    fun `a chart panned under the shapes and the bar does not paint over them`() = runComposeUiTest {
        setContent {
            NotekeaTheme(true) {
                Box(Modifier.size(700.dp, 500.dp)) {
                    ChartEditor(
                        ChartSamples.ORDERS,
                        ChartEditorActions({}),
                        DESCRIPTION
                    )
                }
            }
        }

        waitForIdle()
        val canvas = onNodeWithContentDescription(DESCRIPTION)

        // Their rounded corners show the canvas behind, so only what lies inside the corners' curve is compared.
        val corner = with(density) { NotekeaDimensions.CardRadius.toPx() }

        val areas = listOf(TestTags.CHART_SHAPES, TestTags.CHART_BAR).map {
            onNodeWithTag(testTag = it)
                .fetchSemanticsNode()
                .boundsInRoot
                .deflate(corner)
        }

        val before = inside(
            onRoot().captureToImage(),
            areas
        )

        // Pressed on the empty bottom right corner, the drag pans the chart up and to the left, past its edges.
        canvas.performMouseInput {
            val start = Offset(
                width - 10f,
                height - 10f
            )

            val by = Offset(
                -(width / 2f + 60f),
                -(height / 2f + 60f)
            )

            moveTo(start)
            press()

            repeat(STEPS) { moveBy(by / STEPS.toFloat()) }

            release()
        }

        waitForIdle()

        val after = inside(
            onRoot().captureToImage(),
            areas
        )

        val changed = before.zip(after).count { (was, now) -> was != now }

        assertEquals(
            0,
            changed,
            "pixels of the shapes or the bar changed"
        )
    }

    // The colors of every pixel inside the floating shapes and bar, in order.
    private fun inside(image: ImageBitmap, areas: List<Rect>): List<Int> {
        val pixels = image.toPixelMap()

        return (0 until pixels.height).flatMap { y ->
            (0 until pixels.width)
                .filter { x ->
                    areas.any { area ->
                        area.contains(
                            Offset(
                                x + 0.5f,
                                y + 0.5f
                            )
                        )
                    }
                }.map { x -> pixels[x, y].value.hashCode() }
        }
    }

    private companion object {
        const val DESCRIPTION = "Orders"
        const val STEPS = 10
    }
}
