package app.notekea.chat.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.TestTags
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A file dragged onto the chat (design C of 2026-12-14): rings while it is over, a flight down once dropped. */
@OptIn(ExperimentalTestApi::class)
class ChatDropZoneTest {
    @Test
    fun `a drag over the chat says it takes the file and which kinds, and leaving takes it away`() =
        runComposeUiTest {
            var isOver by mutableStateOf(value = true)

            setContent {
                NotekeaTheme(darkTheme = true) {
                    Box(modifier = Modifier.size(width = WIDTH_DP.dp, height = HEIGHT_DP.dp)) {
                        ChatDropZone(isOver = isOver, isLanding = false)
                    }
                }
            }

            onNodeWithText(text = "Drop to use it in the chat").assertIsDisplayed()
            onNodeWithText(text = "PDF").assertIsDisplayed()

            isOver = false
            waitForIdle()

            assertEquals(
                expected = 0,
                actual = onAllNodesWithTextCount(text = "Drop to use it in the chat")
            )
        }

    @Test
    fun `a dropped file flies down to where its card shows, a drag that leaves stays in place`() {
        val moves = listOf(true, false).map { isLanding -> moveOf(isLanding = isLanding) }

        assertTrue(
            actual = moves[0] > MIN_FLIGHT_PX,
            message = "the dropped file moved ${moves[0]} px down"
        )

        assertTrue(
            actual = moves[1] < 1f,
            message = "the file of a drag that left moved ${moves[1]} px"
        )
    }

    // The code review of 2026-12-14: a small file read before the flight ended sent the file back up.
    @Test
    fun `a dropped file read at once still lands`() {
        val moved = moveOf(isLanding = true, readMs = READ_MS)

        assertTrue(
            actual = moved > MIN_FLIGHT_PX,
            message = "the dropped file moved $moved px down"
        )
    }

    // How far down the file is, part of the way out, after the drag ends dropped or not.
    private fun moveOf(isLanding: Boolean, readMs: Long? = null): Float {
        var moved = 0f

        runComposeUiTest {
            var isOver by mutableStateOf(value = true)
            var isRead by mutableStateOf(value = false)

            setContent {
                NotekeaTheme(darkTheme = true) {
                    Box(modifier = Modifier.size(width = WIDTH_DP.dp, height = HEIGHT_DP.dp)) {
                        ChatDropZone(
                            isOver = isOver,
                            isLanding = isLanding && !isRead
                        )
                    }
                }
            }

            waitForIdle()
            mainClock.autoAdvance = false

            val file = onNodeWithTag(testTag = TestTags.CHAT_DROP_FILE)
            val before = file.fetchSemanticsNode().boundsInRoot.top

            isOver = false

            readMs?.let {
                mainClock.advanceTimeBy(milliseconds = it)
                isRead = true
            }

            mainClock.advanceTimeBy(milliseconds = PART_WAY_MS)

            moved = file.fetchSemanticsNode().boundsInRoot.top - before
        }

        return moved
    }

    private fun ComposeUiTest.onAllNodesWithTextCount(text: String): Int =
        onAllNodes(matcher = hasText(text = text)).fetchSemanticsNodes().size

    private companion object {
        const val HEIGHT_DP = 600
        const val MIN_FLIGHT_PX = 40f
        const val PART_WAY_MS = 200L
        const val READ_MS = 32L
        const val WIDTH_DP = 360
    }
}
