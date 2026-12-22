@file:OptIn(ExperimentalTestApi::class)

package com.testbuddy.crash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The notice's buttons: Copy confirms itself, Report opens the app's form and Close closes; no form, no Report. */
class CrashNoticeContentTest {
    private val config = CrashConfig(
        "Sample",
        "1.0",
        Path.of("/tmp/never"),
        "https://example.com/issues/new"
    )

    @Test
    fun `the buttons copy, report and close`() = runComposeUiTest {
        val events = mutableListOf<String>()

        setContent {
            MaterialTheme {
                CrashNoticeContent(
                    CrashReport("report", "/reports/crash.txt"),
                    config,
                    { events += "copy" },
                    { events += "report $it" },
                    { events += "close" }
                )
            }
        }

        onNodeWithText("Copy details").performClick()
        onNodeWithText("Copied to the clipboard").assertExists()
        onNodeWithText("Report on GitHub").performClick()
        onNodeWithText("Close Sample").performClick()
        onNodeWithText("/reports/crash.txt").assertExists()

        assertEquals(listOf("copy", "report https://example.com/issues/new", "close"), events)
    }

    // On macOS at 200% and on Windows the notice's window is shorter than its text: the text scrolls and the buttons
    // stay inside it.
    @Test
    fun `in a short window the buttons stay inside it`() = runComposeUiTest {
        setContent {
            MaterialTheme {
                Box(
                    Modifier.size(WIDTH_DP.dp, SHORT_HEIGHT_DP.dp)
                ) {
                    CrashNoticeContent(
                        CrashReport(
                            "report",
                            "/reports/" + "long folder/".repeat(20)
                        ),
                        config,
                        {},
                        {},
                        {}
                    )
                }
            }
        }

        val close = onNodeWithText("Close Sample").fetchSemanticsNode().boundsInRoot

        val (height, bottom) = with(density) {
            BUTTON_HEIGHT_DP.dp.toPx() to SHORT_HEIGHT_DP.dp.toPx()
        }

        assertTrue(
            close.height >= height && close.bottom <= bottom,
            "The Close button is at $close"
        )
    }

    @Test
    fun `without an issue form there is no Report button`() = runComposeUiTest {
        setContent {
            MaterialTheme {
                CrashNoticeContent(
                    CrashReport("report", null),
                    config.copy(issueFormUrl = null),
                    {},
                    {},
                    {}
                )
            }
        }

        onAllNodesWithText("Report on GitHub").assertCountEquals(0)
        onNodeWithText("The report could not be saved, but you can still copy it.").assertExists()
    }

    private companion object {
        const val BUTTON_HEIGHT_DP = 40
        const val SHORT_HEIGHT_DP = 220
        const val WIDTH_DP = 560
    }
}
