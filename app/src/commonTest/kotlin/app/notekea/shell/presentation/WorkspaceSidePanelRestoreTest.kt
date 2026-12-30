package app.notekea.shell.presentation

import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModelTestBase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceSidePanelRestoreTest : WorkspaceViewModelTestBase() {
    @Test
    fun `a side panel that could not be restored still hides, and the tabs are restored without it`() =
        runTest(testDispatcher) {
            preferences.isSidePanelUnreadable = true
            val viewModel = started()

            viewModel.onIntent(WorkspaceIntent.OnOpen(AREPAS))
            viewModel.onIntent(WorkspaceIntent.OnSidePanelToggle)
            advanceUntilIdle()

            assertEquals(
                listOf(false, false, true),
                listOf(
                    viewModel.state.value.sidePanel.isVisible,
                    preferences.sidePanel.isVisible,
                    viewModel.state.value.isRestored
                )
            )
        }
}
