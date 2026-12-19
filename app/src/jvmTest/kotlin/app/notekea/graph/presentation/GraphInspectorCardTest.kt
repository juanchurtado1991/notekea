package app.notekea.graph.presentation

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.graph.presentation.model.GraphPreviewData
import app.notekea.graph.presentation.view.GraphInspector
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The selected note's card over the graph's map. */
@OptIn(ExperimentalTestApi::class)
class GraphInspectorCardTest {
    @Test
    fun `the card shows the selected note with Open note while it is open, and nothing once hidden`() {
        assertEquals(
            expected = listOf(1, 0),
            actual = listOf(openButtons(isOpen = true), openButtons(isOpen = false))
        )
    }

    // Review: the card filled its greatest height, a mostly blank box over the map.
    @Test
    fun `the card is as tall as what it says`() = runComposeUiTest {
        setContent {
            NotekeaTheme(darkTheme = false) {
                GraphInspector(
                    state = GraphPreviewData.state.copy(preview = null),
                    onIntent = {},
                    modifier = Modifier.testTag(tag = CARD).heightIn(max = MAX_HEIGHT_DP.dp)
                )
            }
        }

        val height = onNodeWithTag(testTag = CARD).getUnclippedBoundsInRoot().height

        assertTrue(
            actual = height < (MAX_HEIGHT_DP / 2).dp,
            message = "$height"
        )
    }

    private fun openButtons(isOpen: Boolean): Int {
        var count = 0

        runComposeUiTest {
            setContent {
                NotekeaTheme(darkTheme = false) {
                    GraphContent(
                        state = GraphPreviewData.state.copy(isInspectorOpen = isOpen),
                        platformConventions = PreviewPlatformConventions.linux,
                        onIntent = {}
                    )
                }
            }

            count = onAllNodesWithText(text = "Open note").fetchSemanticsNodes().size
        }

        return count
    }

    private companion object {
        const val CARD = "card"
        const val MAX_HEIGHT_DP = 460
    }
}
