package app.notekea.feature.sync.presentation

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.feature.sync.domain.GoneChoice
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class GoneDialogTest {
    @Test
    fun `the missing files are named and each answer is its own choice`() = runComposeUiTest {
        val chosen = mutableListOf<Any>()

        setContent {
            NotekeaTheme(false) {
                GoneDialog(
                    listOf(RelativePath("Trips/Lima.md"), RelativePath("Trips/Map.png")),
                    { chosen += it },
                    { chosen += LATER }
                )
            }
        }

        onNodeWithText("Bring them back").performClick()
        onNodeWithText("Delete them on every device").performClick()
        onNodeWithText("Not now").performClick()
        waitForIdle()

        val named = listOf("2 files are missing", "Trips/Lima", "Trips/Map.png").sumOf {
            onAllNodesWithText(it).fetchSemanticsNodes().size
        }

        assertEquals(listOf<Any>(GoneChoice.BRING_BACK, GoneChoice.DELETE, LATER) to 3, chosen to named)
    }

    @Test
    fun `of thousands of files only those in sight are drawn, and the keyboard reaches the rest`() = runComposeUiTest {
        val notes = (1..5_000).map { RelativePath("Notes/$it.md") }
        setContent { NotekeaTheme(false) { GoneDialog(notes, {}, {}) } }
        val drawn = onAllNodesWithText("Notes/", true).fetchSemanticsNodes().size
        val isLastFar = onAllNodesWithText("Notes/30").fetchSemanticsNodes().isEmpty()

        val list = onNode(hasScrollToIndexAction())
        list.requestFocus()
        list.performKeyInput { repeat(4) { pressKey(Key.PageDown) } }
        waitForIdle()
        val isReached = onAllNodesWithText("Notes/30").fetchSemanticsNodes().isNotEmpty()

        assertEquals(listOf(true, true, true), listOf(drawn in 1..50, isLastFar, isReached))
    }

    private companion object {
        const val LATER = "later"
    }
}
