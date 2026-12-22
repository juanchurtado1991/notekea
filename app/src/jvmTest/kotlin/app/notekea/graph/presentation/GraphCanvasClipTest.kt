package app.notekea.graph.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.graph.presentation.model.GraphPreviewData
import app.notekea.graph.presentation.view.GraphCanvas
import kotlin.test.Test
import kotlin.test.assertEquals

/** The graph stays in its area: zoomed in and dragged, it never paints over the tabs (the smoke of 2026-12-14). */
@OptIn(ExperimentalTestApi::class)
class GraphCanvasClipTest {
    @Test
    fun `a graph zoomed in does not paint over what is above it`() = runComposeUiTest {
        setContent {
            NotekeaTheme(true) {
                Column {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(height = ABOVE_DP.dp)
                            .background(MaterialTheme.colorScheme.surface)
                    )

                    GraphCanvas(
                        GraphPreviewData.state,
                        {},
                        Modifier
                            .size(width = WIDTH_DP.dp, height = HEIGHT_DP.dp)
                            .testTag(MAP)
                    )
                }
            }
        }

        waitForIdle()
        val before = above()

        onNodeWithTag(testTag = MAP).performMouseInput {
            repeat(SCROLLS) { scroll(-1f) }

            // Then dragged up past its top edge, as a note far up is looked at.
            moveTo(center)
            press()

            repeat(STEPS) {
                moveBy(
                    Offset(
                        0f,
                        -height / STEPS.toFloat()
                    )
                )
            }

            release()
        }

        waitForIdle()

        assertEquals(
            0,
            before.zip(above()).count { (was, now) -> was != now },
            "pixels above the graph changed"
        )
    }

    // The colors of every pixel of the band above the graph, in order.
    private fun ComposeUiTest.above(): List<Int> {
        val pixels = onRoot().captureToImage().toPixelMap()
        val band = with(density) { ABOVE_DP.dp.toPx() }.toInt()

        return (0 until band).flatMap { y ->
            (0 until pixels.width).map { x -> pixels[x, y].hashCode() }
        }
    }

    private companion object {
        const val ABOVE_DP = 40
        const val HEIGHT_DP = 400
        const val MAP = "map"
        const val SCROLLS = 30
        const val STEPS = 10
        const val WIDTH_DP = 600
    }
}
