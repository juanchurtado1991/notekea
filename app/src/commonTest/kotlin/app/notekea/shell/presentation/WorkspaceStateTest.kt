package app.notekea.shell.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.shell.domain.EditorPane
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceState
import kotlin.test.Test
import kotlin.test.assertEquals

class WorkspaceStateTest {
    @Test
    fun `the note being read may be the one beside the active tab`() {
        val workspace = Workspace(listOf(EditorPane(listOf(Workspace.GRAPH), 0), EditorPane(listOf(NOTE), 0)))

        assertEquals(NOTE, WorkspaceState(workspace).noteShown)
    }

    @Test
    fun `with only the graph open no note is being read`() {
        val workspace = Workspace(listOf(EditorPane(listOf(Workspace.GRAPH), 0)))

        assertEquals(null, WorkspaceState(workspace).noteShown)
    }

    @Test
    fun `a note hidden behind a tool's tab is still at hand`() {
        val pane = EditorPane(listOf(NOTE, Workspace.QUERY), 1)

        assertEquals(NOTE, WorkspaceState(Workspace(listOf(pane))).noteAtHand)
    }

    private companion object {
        val NOTE = RelativePath("Recipes/Arepas.md")
    }
}
