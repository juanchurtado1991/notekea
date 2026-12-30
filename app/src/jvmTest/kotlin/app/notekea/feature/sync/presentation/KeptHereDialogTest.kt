package app.notekea.feature.sync.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class KeptHereDialogTest {
    @Test
    fun `each file that stays here is named, with why, and may be kept here or synced`() = runComposeUiTest {
        val answers = mutableListOf<Boolean>()

        setContent {
            NotekeaTheme(false) { KeptHereDialog(listOf(RelativePath("Private/Diary.md"))) { answers += it } }
        }

        val named = listOf("Private/Diary.md", "stay on this computer", ".gitignore").map {
            onAllNodesWithText(it, true).fetchSemanticsNodes().size
        }

        listOf("Keep here", "Sync them").forEach { onNodeWithText(it).performClick() }
        waitForIdle()

        assertEquals(listOf(1, 1, 1) to listOf(false, true), named to answers)
    }

    @Test
    fun `a conflict says when your version was never shared`() {
        val told = listOf(true, false).map { isKeptHere ->
            var count = 0

            runComposeUiTest {
                val review = ConflictReview(RelativePath("Plan.md"), "Monday", "Friday", isKeptHere)
                setContent { NotekeaTheme(false) { ConflictDialog(review, {}, {}) } }
                count = onAllNodesWithText("never synced", true).fetchSemanticsNodes().size
            }

            count
        }

        assertEquals(listOf(1, 0), told)
    }

    @Test
    fun `the files that could not be read are named over the notes`() = runComposeUiTest {
        val state = SyncStatusState(unread = listOf(RelativePath("Report.docx"), RelativePath("Trips/Lima.md")))
        setContent { NotekeaTheme(false) { SyncStopBanner(state, {}) } }

        assertEquals(1, onAllNodesWithText("Report.docx, Trips/Lima.md", true).fetchSemanticsNodes().size)
    }
}
