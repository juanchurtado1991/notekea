package app.notekea.tree.presentation.view

import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.tree.presentation.model.TreePreviewData
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlin.test.Test
import kotlin.test.assertEquals

/** Today asks before it makes a note beside one that may already be today's. */
@OptIn(ExperimentalTestApi::class)
class UnclearTodayDialogTest {
    @Test
    fun `the question names the note that may be today's, and each button says what it does`() = runComposeUiTest {
        val intents = mutableListOf<VaultTreeIntent>()
        val unclear = NotesError.DayUnclear(CalendarDate(2026, 10, 27), listOf(RelativePath("Diary/27 X 2026.md")))

        setContent {
            NotekeaTheme(false) {
                VaultTreeContent(
                    TreePreviewData.state().copy(unclearToday = unclear),
                    "Notes",
                    { intents += it },
                    SidebarRailActions()
                ) { Text("Note") }
            }
        }

        onNodeWithText("Diary/27 X 2026", substring = true).assertExists()
        onNodeWithText("Create note").performClick()
        onNodeWithText("Cancel").performClick()
        waitForIdle()

        assertEquals(
            listOf<VaultTreeIntent>(VaultTreeIntent.OnTodayCreate, VaultTreeIntent.OnTodayCancel),
            intents.filterIsInstance<VaultTreeIntent.Day>()
        )
    }
}
