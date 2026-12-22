package app.notekea.shell.presentation.follow

import app.notekea.core.presentation.ViewModelTestBase
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspaceViewModel
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The panels a chat step names, shown in the window. */
class ChatShownStepsTest : ViewModelTestBase() {
    @Test
    fun `the files and the bookmarks show the sidebar and never hide an open one`() = runTest(testDispatcher) {
        val editors = PaneEditors(workspaceViewModel(testDispatcher, FakeWorkspaceStore()), emptyList())
        val sent = mutableListOf<VaultTreeIntent>()

        listOf("files", "Bookmarks", "calendar").forEach { named ->
            showPanel(editors, { sent += it }, {}, named)
        }

        assertEquals(
            listOf<VaultTreeIntent>(VaultTreeIntent.OnSidebarShow, VaultTreeIntent.OnSidebarShow),
            sent
        )
    }
}
