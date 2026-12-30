package app.notekea.shell.presentation.follow

import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.tree.presentation.model.VaultTreeIntent
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.presentation.workspace.PaneEditors
import app.notekea.shell.presentation.workspace.workspaceViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class ChatShownStepsTest : ViewModelTestBase() {
    @Test
    fun `the files and the bookmarks show the sidebar and never hide an open one`() = runTest(testDispatcher) {
        val editors = PaneEditors(workspaceViewModel(testDispatcher, FakeWorkspaceStore()), emptyList())
        val sent = mutableListOf<VaultTreeIntent>()

        listOf("files", "Bookmarks", "calendar").forEach { named ->
            showPanel(editors, { sent += it }, {}, named)
        }

        assertEquals(listOf<VaultTreeIntent>(VaultTreeIntent.OnSidebarShow, VaultTreeIntent.OnSidebarShow), sent)
    }
}
