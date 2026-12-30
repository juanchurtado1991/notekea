package app.notekea.shell.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import app.notekea.core.common.files.RelativePath
import app.notekea.core.designsystem.theme.NotekeaTheme
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.feature.sync.domain.FakeVaultSync
import app.notekea.feature.sync.domain.SyncStatus
import app.notekea.feature.sync.domain.VaultSyncs
import app.notekea.feature.sync.presentation.SyncStatusViewModel
import app.notekea.shell.presentation.follow.SyncConflictsOf
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class SyncConflictsScreenTest {
    @Test
    fun `Review on the banner shows both versions, and a choice closes it`() = runComposeUiTest {
        val sync = FakeVaultSync()
        val store = FakeNoteContentStore()
        store.texts[PLAN] = "Friday"
        store.texts[RelativePath("Plan (conflict).md")] = "Monday"

        val viewModel = SyncStatusViewModel(
            "/vault",
            VaultSyncs { sync },
            store
        )

        sync.status.value = SyncStatus.Conflict(listOf(PLAN))

        setContent {
            NotekeaTheme(false) {
                SyncConflictsOf(viewModel)
            }
        }

        onNodeWithText("Changed here and on another computer: Plan").assertExists()
        onNodeWithText("Review").performClick()
        waitForIdle()
        onNodeWithText("Plan changed in two places").assertExists()
        onNodeWithText("Monday").assertExists()
        onNodeWithText("Friday").assertExists()
        onNodeWithText("Keep mine").performClick()
        waitForIdle()
        onNodeWithText("Plan changed in two places").assertDoesNotExist()
    }

    private companion object {
        val PLAN = RelativePath("Plan.md")
    }
}
