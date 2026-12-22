package com.testbuddy.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.testbuddy.ManualReason
import com.testbuddy.sampleSuite
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * At 200% on macOS and on Windows the manager's window is too short for a case: the case scrolls and its buttons
 * stay inside the window, whole.
 */
class ManagerContentTest {
    private val suite = sampleSuite {
        manual("1.2-01", ManualReason.SYSTEM) {
            prepare("notes")
            title("Opens the note")

            steps(
                (1..STEPS).joinToString("\n") {
                    "$it. Do a long step number $it of the case."
                }
            )

            expected("It opens")
        }
    }
    private val actions = ManagerActions(
        {},
        {},
        {},
        {},
        {},
        {},
        { _, _ -> },
        {},
        {},
        {},
        { null },
        {},
        {}
    )

    @Test
    fun `in a short window a case's buttons stay whole inside it`() = runComposeUiTest {
        setContent {
            AutoTestTheme {
                Box(
                    Modifier.size(WIDTH_DP.dp, SHORT_HEIGHT_DP.dp)
                ) {
                    ManagerContent(
                        suite,
                        "Linux · 1920×1080",
                        Path.of("/home/ana/Documents/Sample QA/Test data"),
                        ManagerState(ManagerTab.MANUAL),
                        actions
                    )
                }
            }
        }

        val (height, bottom) = with(density) {
            BUTTON_HEIGHT_DP.dp.toPx() to SHORT_HEIGHT_DP.dp.toPx()
        }

        listOf("Done, next step ›", "Skip this case ›").forEach { text ->
            val button = onNodeWithText(text).fetchSemanticsNode().boundsInRoot
            assertTrue(button.height >= height && button.bottom <= bottom, "$text is at $button")
        }
    }

    private companion object {
        const val BUTTON_HEIGHT_DP = 36
        const val SHORT_HEIGHT_DP = 420
        const val STEPS = 8
        const val WIDTH_DP = 380
    }
}
