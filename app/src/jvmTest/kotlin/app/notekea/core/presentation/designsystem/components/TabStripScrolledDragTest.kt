package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStrip
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabStripItem
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** A tab dragged along a strip with more tabs than fit. */
@OptIn(ExperimentalTestApi::class)
class TabStripScrolledDragTest {
    @Test
    fun `tabs out of view on the right do not count as passed`() = runComposeUiTest {
        val moves = mutableListOf<Pair<Int, Int>>()

        setContent {
            NotekeaTheme(false) {
                Box(Modifier.size(300.dp, 60.dp)) {
                    NotekeaTabStrip(
                        (0 until TABS).map { NotekeaTabStripItem("$it", "Tab $it", NotekeaIcons.Note) },
                        0,
                        true,
                        "Close",
                        {},
                        {},
                        { _, _ -> },
                        { from, to -> moves += from to to }
                    )
                }
            }
        }

        waitForIdle()
        val first = onNodeWithText("Tab 0").fetchSemanticsNode().boundsInRoot
        val second = onNodeWithText("Tab 1").fetchSemanticsNode().boundsInRoot

        onNodeWithText("Tab 0").performMouseInput {
            moveTo(center)
            press()
            repeat(STEPS) { moveBy(Offset((second.right - first.center.x) / STEPS, 0f)) }
            release()
        }

        waitForIdle()
        assertEquals(listOf(0 to 1), moves)
    }

    private companion object {
        const val STEPS = 8
        const val TABS = 9
    }
}
