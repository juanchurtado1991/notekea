package app.notekea.shell.presentation.workspace.sidepanel

import app.notekea.shell.presentation.workspace.WorkspaceIntent
import kotlin.test.Test
import kotlin.test.assertEquals

/** The side panel's host: its requests go to the tabs, but for showing or hiding it while it floats. */
class SidePanelHostTest {
    @Test
    fun `while the panel floats over a narrow window, its button opens and closes it there only`() {
        val sent = mutableListOf<WorkspaceIntent.SidePanel>()

        val host = SidePanelHost(send = { sent += it })

        host.onIntent(intent = WorkspaceIntent.OnSidePanelToggle)
        host.isOverlay = true
        host.onIntent(intent = WorkspaceIntent.OnSidePanelToggle)
        val opened = host.isOverlayOpen
        host.onIntent(intent = WorkspaceIntent.OnSidePanelToggle)
        host.onIntent(intent = WorkspaceIntent.OnOutlineFocusRequest)

        assertEquals(
            expected = Triple(
                true,
                false,
                listOf(WorkspaceIntent.OnSidePanelToggle, WorkspaceIntent.OnOutlineFocusRequest)
            ),
            actual = Triple(opened, host.isOverlayOpen, sent.toList())
        )
    }
}
