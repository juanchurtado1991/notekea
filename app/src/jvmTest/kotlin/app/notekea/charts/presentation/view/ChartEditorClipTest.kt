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
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chart stays in its own area: a chart panned toward the shapes and the bar above never paints over them. */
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
            val area = canvas.fetchSemanticsNode().boundsInRoot

            val before = outside(
                image = onRoot().captureToImage(),
                area = area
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

            val after = outside(
                image = onRoot().captureToImage(),
                area = area
            )

            val changed = before.zip(after).count { (was, now) -> was != now }

            assertEquals(
                expected = 0,
                actual = changed,
                message = "pixels changed outside the canvas"
            )
        }

    // The colors of every pixel outside the canvas, in order.
    private fun outside(image: ImageBitmap, area: Rect): List<Int> {
        val pixels = image.toPixelMap()

        return (0 until pixels.height).flatMap { y ->
            (0 until pixels.width)
                .filterNot { x ->
                    area.contains(
                        offset = Offset(
                            x = x + 0.5f,
                            y = y + 0.5f
                        )
                    )
                }
                .map { x -> pixels[x, y].value.hashCode() }
        }
    }

    private companion object {
        const val DESCRIPTION = "Orders"
        const val STEPS = 10
    }
}
