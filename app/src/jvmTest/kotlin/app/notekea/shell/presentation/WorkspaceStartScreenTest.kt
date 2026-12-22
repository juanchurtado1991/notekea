package app.notekea.shell.presentation

import androidx.compose.material3.Text
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.presentation.UiThread
import app.notekea.core.presentation.clickText
import app.notekea.core.presentation.descriptions
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaTheme
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceContent
import app.notekea.shell.presentation.workspace.WorkspaceStartActions
import app.notekea.shell.presentation.workspace.WorkspaceState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The editor without tabs and the tab of an unsaved note, rendered headless: each start action runs
 * its own action, and only the unsaved note's tab shows the dot that says so.
 */
class WorkspaceStartScreenTest {
    private val notes = listOf("Welcome.md", "Ideas.md").map { RelativePath(it) }
    private val tree = notes.fold(VaultTree.EMPTY) { tree, path ->
        tree.withNote(
            NoteEntry(file(path.value), NoteMetadata.NONE)
        )
    }

    @Test
    fun `an editor without tabs offers find a note, a new note, today's note and a search, each doing its own`() {
        val chosen = mutableListOf<String>()

        val actions = WorkspaceStartActions(
            { chosen += FIND },
            { chosen += NEW },
            { chosen += TODAY },
            { chosen += SEARCH }
        )

        UiThread.run {
            scene(
                workspace = Workspace.EMPTY,
                actions = actions,
                unsaved = emptySet()
            ).use { scene ->
                scene.render(0L)

                listOf(SEARCH, TODAY, NEW, FIND).forEach {
                    scene.clickText(it) { scene.render(0L) }
                }
            }
        }

        assertEquals(
            listOf(SEARCH, TODAY, NEW, FIND),
            chosen
        )
    }

    @Test
    fun `only the tab of a note with unsaved changes shows the unsaved dot`() {
        var descriptions = emptyList<String>()
        val workspace = notes.fold(Workspace.EMPTY) { it, path -> it.open(path) }

        UiThread.run {
            scene(
                workspace = workspace,
                actions = WorkspaceStartActions(),
                unsaved = setOf(notes[0])
            ).use { scene ->
                scene.render(0L)
                descriptions = scene.descriptions()
            }
        }

        assertEquals(
            1,
            descriptions.count { it == UNSAVED }
        )
    }

    private fun scene(
        workspace: Workspace,
        actions: WorkspaceStartActions,
        unsaved: Set<RelativePath>
    ) = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
        NotekeaTheme(false) {
            WorkspaceContent(
                WorkspaceState(workspace, tree = tree),
                PreviewPlatformConventions.linux,
                {},
                actions,
                unsaved
            ) { _, path, _ -> Text(path.value) }
        }
    }

    companion object {
        private const val FIND = "Find a note"
        private const val HEIGHT = 600
        private const val NEW = "New note"
        private const val SEARCH = "Search in notes"
        private const val TODAY = "Today’s note"
        private const val UNSAVED = "Unsaved changes"
        private const val WIDTH = 1000
    }
}
