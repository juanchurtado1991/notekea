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
    fun `a chart panned under the shapes and the bar does not paint over them`() =
        runComposeUiTest {
            setContent {
                NotekeaTheme(darkTheme = true) {
                    Box(modifier = Modifier.size(width = 700.dp, height = 500.dp)) {
                        ChartEditor(
                            chart = ChartSamples.ORDERS,
                            actions = ChartEditorActions(onEdit = {}),
                            description = DESCRIPTION
                        )
                    }
                }
            }

            waitForIdle()
            val canvas = onNodeWithContentDescription(label = DESCRIPTION)

            // Their rounded corners show the canvas behind, so only what lies inside the corners' curve is compared.
            val corner = with(density) { NotekeaDimensions.CardRadius.toPx() }

            val areas = listOf(TestTags.CHART_SHAPES, TestTags.CHART_BAR).map {
                onNodeWithTag(testTag = it)
                    .fetchSemanticsNode()
                    .boundsInRoot
                    .deflate(delta = corner)
            }

            val before = inside(
                image = onRoot().captureToImage(),
                areas = areas
            )

            // Pressed on the empty bottom right corner, the drag pans the chart up and to the left, past its edges.
            canvas.performMouseInput {
                val start = Offset(
                    x = width - 10f,
                    y = height - 10f
                )

                val by = Offset(
                    x = -(width / 2f + 60f),
                    y = -(height / 2f + 60f)
                )

                moveTo(position = start)
                press()

                repeat(times = STEPS) { moveBy(delta = by / STEPS.toFloat()) }

                release()
            }

            waitForIdle()

            val after = inside(
                image = onRoot().captureToImage(),
                areas = areas
            )

            val changed = before.zip(after).count { (was, now) -> was != now }

            assertEquals(
                expected = 0,
                actual = changed,
                message = "pixels of the shapes or the bar changed"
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
                            offset = Offset(
                                x = x + 0.5f,
                                y = y + 0.5f
                            )
                        )
                    }
                }
                .map { x -> pixels[x, y].value.hashCode() }
        }
    }

    private companion object {
        const val DESCRIPTION = "Orders"
        const val STEPS = 10
    }
}
