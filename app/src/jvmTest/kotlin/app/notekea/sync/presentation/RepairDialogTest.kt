package app.notekea.sync.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.sync.domain.RepairChoice
import kotlin.test.Test
import kotlin.test.assertEquals

/** The two ways to repair a vault left in the middle of a merge, on screen (2026-11-14). */
@OptIn(ExperimentalTestApi::class)
class RepairDialogTest {
    @Test
    fun `each way to repair is its own choice, the files changed here are named, and Not now changes nothing`() =
        runComposeUiTest {
            val chosen = mutableListOf<Any>()

            setContent {
                NotekeaTheme(false) {
                    RepairDialog(
                        (1..8).map { RelativePath("Notes/Note $it.md") },
                        { chosen += it },
                        { chosen += LATER }
                    )
                }
            }

            onNodeWithText("Keep my changes").performClick()
            onNodeWithText("Go back to the repository").performClick()
            onNodeWithText("Not now").performClick()
            waitForIdle()

            val named = onAllNodesWithText(
                "Note 1, Note 2, Note 3, Note 4, Note 5, Note 6 +2",
                true
            ).fetchSemanticsNodes().size

            assertEquals(
                listOf<Any>(
                    listOf(RepairChoice.KEEP_MINE, RepairChoice.TAKE_REMOTE, LATER),
                    1
                ),
                listOf<Any>(chosen, named)
            )
        }

    private companion object {
        const val LATER = "later"
    }
}
